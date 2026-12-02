import { useState, useEffect } from 'react';
import { useMsal } from '@azure/msal-react';
import { api } from '../services/api';

export default function Reports() {

  const { instance, accounts } = useMsal();

  const account =
    instance.getActiveAccount() || accounts[0];

  const accountId = account?.homeAccountId;
  const tenantId = account?.tenantId;

  const [kpis, setKpis] = useState(null);
  const [topServices, setTopServices] = useState([]);
  const [range, setRange] = useState('last24h');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [refresh, setRefresh] = useState(0);

  // CONSULTAR MICROSERVICIO DE REPORTERIA
  useEffect(() => {

    let active = true;

    const fetchReportsData = async () => {

      setLoading(true);
      setError('');

      try {

        const currentAccount = instance.getAllAccounts().find(
          item => item.homeAccountId === accountId && item.tenantId === tenantId
        );

        if (!currentAccount) {
          throw new Error('No hay una cuenta autenticada disponible');
        }

        // OBTENER TOKEN DE MICROSOFT ENTRA ID
        const response = await instance.acquireTokenSilent({
          scopes: [
            import.meta.env.VITE_AZURE_API_SCOPE ||
            `${import.meta.env.VITE_AZURE_CLIENT_ID}/.default`
          ],
          account: currentAccount
        });

        if (!active) return;

        const token = response.accessToken;

        const [kpiData, servicesData] = await Promise.all([
          api.getKpis(token, { range }),
          api.getTopServices(token, { range })
        ]);

        if (active) {
          setKpis(kpiData);
          setTopServices(servicesData?.topServices || []);
        }

      } catch (err) {

        console.error('Error al cargar reportes:', err);

        if (active) {
          setError('No fue posible cargar los indicadores de reportería.');
          setKpis(null);
          setTopServices([]);
        }

      } finally {

        if (active) {
          setLoading(false);
        }

      }
    };

    if (accountId) {
      fetchReportsData();
    } else {
      setKpis(null);
      setTopServices([]);
      setLoading(false);
    }

    return () => {
      active = false;
    };

  }, [instance, accountId, tenantId, range, refresh]);

  // INDICADORES REALES
  const totalOrders = kpis?.totalOrdenes ?? 0;
  const closedOrders = kpis?.ordenesCerradas ?? 0;

  const activeOrders =
    (kpis?.ordenesCreadas ?? 0) +
    (kpis?.ordenesAsignadas ?? 0) +
    (kpis?.ordenesEnDesplazamiento ?? 0) +
    (kpis?.ordenesEnEjecucion ?? 0);

  const closureRate = totalOrders > 0
    ? Math.round((closedOrders / totalOrders) * 100)
    : null;

  const averageTime =
    kpis?.tiempoPromedioResolucionHoras;

  // DISTRIBUCION REAL DE ESTADOS
  const statusData = [
    {
      label: 'Creadas',
      value: kpis?.ordenesCreadas ?? 0,
      color: '#3b82f6'
    },
    {
      label: 'Asignadas',
      value: kpis?.ordenesAsignadas ?? 0,
      color: '#8b5cf6'
    },
    {
      label: 'Desplazamiento',
      value: kpis?.ordenesEnDesplazamiento ?? 0,
      color: '#f59e0b'
    },
    {
      label: 'En ejecución',
      value: kpis?.ordenesEnEjecucion ?? 0,
      color: '#06b6d4'
    },
    {
      label: 'Cerradas',
      value: kpis?.ordenesCerradas ?? 0,
      color: '#10b981'
    },
    {
      label: 'Canceladas',
      value: kpis?.ordenesCanceladas ?? 0,
      color: '#ef4444'
    }
  ];

  const maxValue = Math.max(
    ...statusData.map(item => item.value),
    1
  );

  const showValue = (value) => {
    if (loading) return '...';
    if (error || !kpis) return '—';
    return value;
  };

  return (
    <>
      <div className="page-heading">

        <div>
          <span className="eyebrow">REPORTERÍA</span>

          <h1>KPIs de la red</h1>

          <p>
            Indicadores alimentados por eventos
            operacionales de Kafka.
          </p>
        </div>

      </div>

      {/* FILTROS DE REPORTERIA */}
      <article
        className="card"
        style={{
          padding: '15px',
          marginBottom: '20px',
          display: 'flex',
          alignItems: 'center',
          flexWrap: 'wrap',
          gap: '12px'
        }}
      >

        <label htmlFor="report-range">
          Período de consulta:
        </label>

        <select
          id="report-range"
          value={range}
          onChange={e => setRange(e.target.value)}
          style={{
            padding: '8px 12px',
            borderRadius: '6px',
            border: '1px solid #cbd5e1'
          }}
        >

          <option value="last24h">
            Últimas 24 horas
          </option>

          <option value="last7d">
            Últimos 7 días
          </option>

          <option value="last30d">
            Últimos 30 días
          </option>

        </select>

        <button
          onClick={() => setRefresh(value => value + 1)}
          disabled={loading}
          style={{
            padding: '9px 16px',
            border: 'none',
            borderRadius: '6px',
            background: '#3b82f6',
            color: 'white',
            cursor: loading ? 'default' : 'pointer'
          }}
        >
          {loading ? 'Cargando...' : 'Actualizar'}
        </button>

      </article>

      {/* MENSAJE DE ERROR */}
      {error && (

        <article
          className="card"
          role="alert"
          style={{
            padding: '15px',
            marginBottom: '20px',
            color: '#b91c1c',
            background: '#fef2f2'
          }}
        >
          {error}
        </article>

      )}

      {/* TARJETAS DE INDICADORES */}
      <section
        className="summary-strip"
        style={{
          display: 'grid',
          gridTemplateColumns:
            'repeat(auto-fit, minmax(180px, 1fr))',
          gap: '15px',
          marginBottom: '25px'
        }}
      >

        {/* TOTAL DE ORDENES */}
        <article
          className="card"
          style={{ padding: '20px' }}
        >

          <div style={{
            color: '#64748b',
            fontSize: '13px',
            marginBottom: '5px'
          }}>
            Total órdenes
          </div>

          <div style={{
            fontSize: '28px',
            fontWeight: 'bold'
          }}>
            {showValue(totalOrders)}
          </div>

          <div style={{
            fontSize: '12px',
            color: '#3b82f6',
            marginTop: '5px'
          }}>
            Órdenes registradas en el período
          </div>

        </article>

        {/* TIEMPO PROMEDIO DE RESOLUCION */}
        <article
          className="card"
          style={{ padding: '20px' }}
        >

          <div style={{
            color: '#64748b',
            fontSize: '13px',
            marginBottom: '5px'
          }}>
            Resolución promedio
          </div>

          <div style={{
            fontSize: '28px',
            fontWeight: 'bold'
          }}>

            {showValue(
              averageTime != null
                ? `${averageTime.toFixed(2)} h`
                : 'Sin datos'
            )}

          </div>

          <div style={{
            fontSize: '12px',
            color: '#64748b',
            marginTop: '5px'
          }}>
            Tiempo promedio de resolución
          </div>

        </article>

        {/* TASA DE CIERRE */}
        <article
          className="card"
          style={{ padding: '20px' }}
        >

          <div style={{
            color: '#64748b',
            fontSize: '13px',
            marginBottom: '5px'
          }}>
            Tasa de cierre
          </div>

          <div style={{
            fontSize: '28px',
            fontWeight: 'bold',
            color: '#10b981'
          }}>

            {showValue(
              closureRate != null
                ? `${closureRate}%`
                : 'Sin datos'
            )}

          </div>

          <div style={{
            fontSize: '12px',
            color: '#64748b',
            marginTop: '5px'
          }}>
            {showValue(closedOrders)} órdenes cerradas
          </div>

        </article>

        {/* DEMANDA ACTIVA */}
        <article
          className="card"
          style={{ padding: '20px' }}
        >

          <div style={{
            color: '#64748b',
            fontSize: '13px',
            marginBottom: '5px'
          }}>
            Demanda activa
          </div>

          <div style={{
            fontSize: '28px',
            fontWeight: 'bold',
            color: '#3b82f6'
          }}>
            {showValue(activeOrders)}
          </div>

          <div style={{
            fontSize: '12px',
            color: '#64748b',
            marginTop: '5px'
          }}>
            Órdenes pendientes o en proceso
          </div>

        </article>

      </section>

      <div style={{
        display: 'grid',
        gridTemplateColumns:
          'repeat(auto-fit, minmax(280px, 1fr))',
        gap: '20px'
      }}>

        {/* GRAFICO DE ESTADOS REALES */}
        <article
          className="card"
          style={{ padding: '20px' }}
        >

          <h3 style={{ marginBottom: '5px' }}>
            Órdenes por estado
          </h3>

          <p style={{
            fontSize: '12px',
            color: '#64748b',
            marginBottom: '25px'
          }}>
            Distribución de órdenes procesadas
            mediante Kafka
          </p>

          {loading ? (

            <p>Cargando indicadores...</p>

          ) : error || !kpis ? (

            <p>Indicadores no disponibles.</p>

          ) : totalOrders === 0 ? (

            <p>No hay órdenes registradas en el período.</p>

          ) : (

            <div style={{
              display: 'flex',
              flexDirection: 'column',
              gap: '18px'
            }}>

              {statusData.map(item => (

                <div key={item.label}>

                  <div style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    fontSize: '13px',
                    marginBottom: '6px'
                  }}>

                    <span>{item.label}</span>

                    <strong>{item.value}</strong>

                  </div>

                  <div style={{
                    height: '12px',
                    background: '#e2e8f0',
                    borderRadius: '6px',
                    overflow: 'hidden'
                  }}>

                    <div style={{
                      height: '100%',
                      width:
                        `${(item.value / maxValue) * 100}%`,
                      background: item.color,
                      borderRadius: '6px'
                    }} />

                  </div>

                </div>

              ))}

            </div>

          )}

        </article>

        {/* SERVICIOS MAS SOLICITADOS */}
        <article
          className="card"
          style={{ padding: '20px' }}
        >

          <h3 style={{ marginBottom: '5px' }}>
            Servicios más requeridos
          </h3>

          <p style={{
            fontSize: '12px',
            color: '#64748b',
            marginBottom: '20px'
          }}>
            Basado en eventos reales de órdenes
            de trabajo
          </p>

          {loading ? (

            <p>Cargando servicios...</p>

          ) : error ? (

            <p>Información no disponible.</p>

          ) : topServices.length === 0 ? (

            <p style={{
              fontSize: '13px',
              color: '#64748b'
            }}>
              No hay servicios registrados en el período.
            </p>

          ) : (

            <div style={{
              display: 'flex',
              flexDirection: 'column',
              gap: '15px'
            }}>

              {topServices.map((item, idx) => (

                <div
                  key={`${item.servicio}-${idx}`}
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    borderBottom: '1px solid #f1f5f9',
                    paddingBottom: '10px',
                    gap: '12px'
                  }}
                >

                  <span style={{
                    fontSize: '13px',
                    color: '#334155',
                    overflowWrap: 'anywhere'
                  }}>
                    {item.servicio}
                  </span>

                  <b style={{
                    color: '#3b82f6',
                    fontSize: '14px'
                  }}>
                    {item.cantidad}
                  </b>

                </div>

              ))}

            </div>

          )}

        </article>

      </div>
    </>
  );
}