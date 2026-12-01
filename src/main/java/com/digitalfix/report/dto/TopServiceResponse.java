
package com.digitalfix.report.dto;

import java.util.List;

public record TopServiceResponse(

        String range,

        List<ServiceCount> topServices

) {

    public record ServiceCount(

            String servicio,

            long cantidad

    ) {
    }
}
