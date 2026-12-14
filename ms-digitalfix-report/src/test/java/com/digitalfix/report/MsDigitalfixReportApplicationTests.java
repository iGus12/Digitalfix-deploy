
package com.digitalfix.report;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {
    "digitalfix.kafka.enabled=false",
    "spring.kafka.listener.auto-startup=false"
})
@ActiveProfiles("local")
class MsDigitalfixReportApplicationTests {

    @Test
    void contextLoads() {
    }
}
