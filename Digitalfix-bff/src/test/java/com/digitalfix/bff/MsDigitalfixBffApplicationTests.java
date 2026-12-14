
package com.digitalfix.bff;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
    "digitalfix.catalog.url=http://localhost:8081/api/catalog/services",
    "digitalfix.workorders.url=http://localhost:8082/api/workorders",
    "digitalfix.report.url=http://localhost:8084/api/report",
    "digitalfix.audit.url=http://localhost:8087/api/audit",
    "digitalfix.notificaciones.url=http://localhost:8083",
    "digitalfix.cors.allowed-origins=http://localhost:5173"
})
class MsDigitalfixBffApplicationTests {

    @Test
    void contextLoads() {
    }
}
