package com.vantara.platform.iot;

import com.vantara.platform.iam.infrastructure.tokens.jwt.services.TokenServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "iot.simulation.enabled=true", "iot.simulation.tick-seconds=1",
        "spring.datasource.url=jdbc:h2:mem:iot_http_validation;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"})
@ActiveProfiles("test")
class IotRealHttpIntegrationTest {
    @LocalServerPort int port;
    @Autowired JdbcTemplate db;
    @Autowired TokenServiceImpl tokens;
    final HttpClient http = HttpClient.newHttpClient();

    HttpResponse<String> call(String method, String path, String token, String json) throws Exception {
        var b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).timeout(Duration.ofSeconds(10))
                .header("Authorization", "Bearer " + token);
        if (json != null) b.header("Content-Type", "application/json");
        var response = http.send(b.method(method, json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json)).build(), HttpResponse.BodyHandlers.ofString());
        System.out.println("IOT_VALIDATION " + method + " " + path + " status=" + response.statusCode() + " body=" + response.body());
        return response;
    }
    void user(long id, String email, String role) {
        db.update("insert into users (id,email,password_hash,status,created_at,updated_at) values (?,?,?,'ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)", id,email,"test-hash");
        db.update("insert into user_roles (user_id, role_id) select ?, id from roles where name=?", id,role);
        db.update("insert into profile_profiles (user_id,full_name,theme,locale,created_at,updated_at) values (?,?,'light','es',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)", id,email);
    }
    void animal(String id, String tag) {
        db.update("insert into animals (id,rancher_id,lot_id,ear_tag,name,species,breed,sex,birth_date,weight,status,registered_at) values (?,'901','validation-lot',?,?,'bovine','test','female',DATE '2020-01-01',400,'active',DATE '2020-01-01')", id,tag,tag);
    }
    int count(String sql, Object... args) { return db.queryForObject(sql, Integer.class, args); }
    void awaitCare(String animal) throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(25).toNanos();
        while (System.nanoTime() < deadline) {
            if (count("select count(*) from iot_cares where animal_id=?",animal) > 0) return;
            Thread.sleep(250);
        }
        fail("No care was created for " + animal);
    }
    @Test void feverOverHttpCreatesCareAndPendingAssignmentWithoutDuplicates() throws Exception {
        user(901,"rancher-validation@example.test","ROLE_RANCHER");
        user(902,"vet-validation@example.test","ROLE_VETERINARIAN");
        db.update("insert into lots (id,rancher_id,name,purpose,status) values ('validation-lot','901','Validation','test','active')");
        animal("animal-with-vet","VET-1"); animal("animal-without-vet","NO-VET-1");
        db.update("insert into appointments (id,rancher_id,veterinarian_id,requested_by,origin,scheduled_at,reason,status,created_at) values ('prior-appointment',901,902,901,'RANCHER_REQUEST',CURRENT_TIMESTAMP,'prior visit','completed',CURRENT_DATE)");
        db.update("insert into appointment_animals (id,appointment_id,animal_id) values ('prior-link','prior-appointment','animal-with-vet')");
        String rancher = tokens.generateToken(901L), vet = tokens.generateToken(902L);
        for (String animal : new String[]{"animal-with-vet","animal-without-vet"}) {
            assertEquals(200, call("PUT","/api/v1/iot/devices/"+animal,rancher,null).statusCode());
            assertEquals(202, call("POST","/api/v1/iot/animals/"+animal+"/simulations",rancher,"{\"scenario\":\"FEVER\"}").statusCode());
        }
        awaitCare("animal-with-vet"); awaitCare("animal-without-vet");
        var vitals = call("GET","/api/v1/iot/animals/animal-with-vet/vitals",rancher,null);
        assertEquals(200,vitals.statusCode()); assertTrue(vitals.body().contains("CRITICAL"));
        assertEquals(1,count("select count(*) from iot_cares where animal_id='animal-with-vet'"));
        assertEquals(1,count("select count(*) from iot_cares c join appointments a on a.id=c.appointment_id join appointment_animals aa on aa.appointment_id=a.id where c.animal_id='animal-with-vet' and c.status='SCHEDULED' and a.origin='IOT' and a.veterinarian_id=902 and aa.animal_id=c.animal_id"));
        assertEquals(1,count("select count(*) from iot_cares where animal_id='animal-without-vet' and status='PENDING_ASSIGNMENT' and appointment_id is null"));
        assertEquals(0,count("select count(*) from appointments a join appointment_animals aa on aa.appointment_id=a.id where aa.animal_id='animal-without-vet'"));
        var appointments = call("GET","/api/v1/appointments",rancher,null); assertEquals(200,appointments.statusCode()); assertTrue(appointments.body().contains("\"origin\":\"IOT\""));
        var links = call("GET","/api/v1/appointmentAnimals?animalId=animal-with-vet",rancher,null); assertEquals(200,links.statusCode()); assertTrue(links.body().contains("animal-with-vet"));
        var vetNotice = call("GET","/api/v1/notifications",vet,null); assertEquals(200,vetNotice.statusCode()); assertTrue(vetNotice.body().contains("Cita veterinaria IoT crítica"));
        var rancherNotice = call("GET","/api/v1/notifications",rancher,null); assertEquals(200,rancherNotice.statusCode()); assertTrue(rancherNotice.body().contains("Alerta crítica de salud")); assertTrue(rancherNotice.body().contains("pendiente de asignación"));
        assertEquals(202,call("POST","/api/v1/iot/animals/animal-with-vet/simulations",rancher,"{\"scenario\":\"FEVER\"}").statusCode());
        Thread.sleep(4000);
        assertEquals(1,count("select count(*) from iot_cares where animal_id='animal-with-vet'"));
        assertEquals(1,count("select count(*) from appointments where origin='IOT' and veterinarian_id=902"));
        assertEquals(1,count("select count(*) from notifications where recipient_user_id=902"));
        System.out.println("IOT_VALIDATION persisted: SCHEDULED=1 PENDING_ASSIGNMENT=1 IOT_APPOINTMENTS=1 VET_NOTIFICATIONS=1");
    }
}
