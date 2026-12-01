
package com.digitalfix.report.dto;

public record KpiResponse(

        String range,

        long totalOrdenes,

        long ordenesCreadas,

        long ordenesAsignadas,

        long ordenesEnDesplazamiento,

        long ordenesEnEjecucion,

        long ordenesCerradas,

        long ordenesCanceladas,

        Double tiempoPromedioResolucionHoras

) {
}
