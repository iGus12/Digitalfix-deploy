import { useState, useEffect, useCallback } from 'react'
import { useMsal } from '@azure/msal-react'
import { api } from '../services/api'
import { ArrowUpRight } from 'lucide-react'
import { Link } from 'react-router-dom'

const STATUS_DATA = [
  { status: 'CREADA', label: 'Creadas / Pendientes', color: '#f59e0b' },
  { status: 'ASIGNADA', label: 'Asignadas', color: '#8b5cf6' },
  { status: 'EN_DESPLAZAMIENTO', label: 'En desplazamiento', color: '#06b6d4' },
  { status: 'EN_EJECUCION', label: 'En ejecución', color: '#3b82f6' },
  { status: 'CERRADA', label: 'Cerradas', color: '#10b981' },
  { status: 'CANCELADA', label: 'Canceladas', color: '#ef4444' }
]

export default function Dashboard() {

  const { instance, accounts } = useMsal()

  const account =
    instance.getActiveAccount() || accounts[0]

  const accountId = account?.homeAccountId

  const userName = account?.name
    ? account.name.split(' ')[0]
    : 'Usuario'

  const [orders, setOrders] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  // CONSULTAR ORDENES REALES
  const fetchDashboardData = useCallback(async () => {

    setLoading(true)
    setError('')

    try {

      const currentAccount = instance.getAllAccounts().find(
        item => item.homeAccountId === accountId
      )

      if (!currentAccount) {
        throw new Error('No hay una cuenta activa')
      }

      const response = await instance.acquireTokenSilent({
        scopes: [
          import.meta.env.VITE_AZURE_API_SCOPE ||
          `${import.meta.env.VITE_AZURE_CLIENT_ID}/.default`
        ],
        account: currentAccount
      })

      const data = await api.getWorkorders(
        response.accessToken
      )

      if (!Array.isArray(data)) {
        throw new Error('Respuesta de órdenes inválida')
      }

      setOrders(data)

    } catch (err) {

      console.error(
        'Error al cargar el dashboard:',
        err
      )

      setError(
        'No fue posible consultar las operaciones de DigitalFix.'
      )

      setOrders([])

    } finally {

      setLoading(false)

    }

  }, [instance, accountId])

  useEffect(() => {

    if (accountId) {
      fetchDashboardData()
    } else {
      setLoading(false)
    }

  }, [accountId, fetchDashboardData])

  // NORMALIZAR ESTADO
  const getStatus = (order) =>
    String(order.status || '').toUpperCase()

  // ORDENES ACTIVAS
  const activeOrders = orders.filter(order =>
    [
      'CREADA',
      'ASIGNADA',
      'EN_DESPLAZAMIENTO',
      'EN_EJECUCION'
    ].includes(getStatus(order))
  )

  const activeOrdersCount = activeOrders.length

  // ORDENES CERRADAS
  const closedOrders = orders.filter(order =>
    getStatus(order) === 'CERRADA'
  )

  const closedOrdersCount = closedOrders.length

  // ORDENES SIN TECNICO ASIGNADO
  const pendingAttentionCount = activeOrders.filter(order => {

    const technician = String(
      order.technician || order.tech || ''
    ).trim().toLowerCase()

    return !technician ||
      technician === 'sin asignar'

  }).length

  // TIEMPO PROMEDIO REAL DE RESOLUCION
  const resolutionTimes = closedOrders

    .filter(order =>
      order.createdAt && order.closedAt
    )

    .map(order => {

      const start = new Date(order.createdAt).getTime()
      const end = new Date(order.closedAt).getTime()

      return (end - start) / 60000

    })

    .filter(time =>
      Number.isFinite(time) && time >= 0
    )

  const averageTime = resolutionTimes.length > 0

    ? resolutionTimes.reduce(
        (total, time) => total + time,
        0
      ) / resolutionTimes.length

    : null

  // FORMATEAR TIEMPO DE RESOLUCION
  const formatTime = (minutes) => {

    if (minutes === null) return 'Sin datos'

    if (minutes < 60) {
      return `${Math.round(minutes)} min`
    }

    return `${(minutes / 60).toFixed(1)} h`

  }

  // DISTRIBUCION REAL DE ESTADOS
  const statusDistribution = STATUS_DATA.map(item => ({

    ...item,

    count: orders.filter(order =>
      getStatus(order) === item.status
    ).length

  }))

  // ULTIMAS CINCO ORDENES
  const recentOrders = [...orders]

    .sort((a, b) => {

      const dateA = new Date(a.createdAt || 0).getTime()
      const dateB = new Date(b.createdAt || 0).getTime()

      return dateB - dateA

    })

    .slice(0, 5)

  // MOSTRAR INDICADORES
  const showValue = (value) => {

    if (loading) return '...'

    if (error) return '—'

    return value

  }

  return (
    <>

      <div className="page-heading">

        <div>

          <span className="eyebrow">
            RESUMEN OPERACIONAL
          </span>

          <h1>Hola, {userName.toUpperCase()}</h1>

          <p>
            Este es el estado actual de las operaciones
            de DigitalFix.
          </p>

        </div>

        <button
          className="btn secondary"
          onClick={fetchDashboardData}
          disabled={loading}
        >

          {loading ? 'Cargando...' : 'Actualizar'}

          <ArrowUpRight size={16} />

        </button>

      </div>

      {/* MENSAJE DE ERROR */}
      {error && (

        <div
          role="alert"
          style={{
            background: '#fee2e2',
            color: '#b91c1c',
            padding: '12px 16px',
            borderRadius: '8px',
            marginBottom: '20px'
          }}
        >

          {error}

        </div>

      )}

      {/* INDICADORES OPERACIONALES */}
      <section
        className="summary-strip"
        style={{
          display: 'grid',
          gridTemplateColumns:
            'repeat(auto-fit, minmax(170px, 1fr))',
          gap: '15px',
          marginBottom: '25px'
        }}
      >

        <article
          className="card"
          style={{ padding: '20px' }}
        >

          <div style={{
            color: '#64748b',
            fontSize: '13px',
            marginBottom: '5px'
          }}>
            Órdenes activas
          </div>

          <div style={{
            fontSize: '28px',
            fontWeight: 'bold'
          }}>
            {showValue(activeOrdersCount)}
          </div>

          <div style={{
            fontSize: '12px',
            color: '#3b82f6',
            marginTop: '5px'
          }}>
            Órdenes pendientes o en proceso
          </div>

        </article>

        <article
          className="card"
          style={{ padding: '20px' }}
        >

          <div style={{
            color: '#64748b',
            fontSize: '13px',
            marginBottom: '5px'
          }}>
            Tiempo promedio
          </div>

          <div style={{
            fontSize: '28px',
            fontWeight: 'bold'
          }}>
            {showValue(formatTime(averageTime))}
          </div>

          <div style={{
            fontSize: '12px',
            color: '#64748b',
            marginTop: '5px'
          }}>
            Tiempo real de resolución
          </div>

        </article>

        <article
          className="card"
          style={{ padding: '20px' }}
        >

          <div style={{
            color: '#64748b',
            fontSize: '13px',
            marginBottom: '5px'
          }}>
            Cerradas totales
          </div>

          <div style={{
            fontSize: '28px',
            fontWeight: 'bold',
            color: '#10b981'
          }}>
            {showValue(closedOrdersCount)}
          </div>

          <div style={{
            fontSize: '12px',
            color: '#10b981',
            marginTop: '5px'
          }}>
            Órdenes finalizadas
          </div>

        </article>

        <article
          className="card"
          style={{ padding: '20px' }}
        >

          <div style={{
            color: '#64748b',
            fontSize: '13px',
            marginBottom: '5px'
          }}>
            Requieren atención
          </div>

          <div style={{
            fontSize: '28px',
            fontWeight: 'bold',
            color: '#f59e0b'
          }}>
            {showValue(pendingAttentionCount)}
          </div>

          <div style={{
            fontSize: '12px',
            color: '#f59e0b',
            marginTop: '5px'
          }}>
            Sin técnico asignado
          </div>

        </article>

      </section>

      <div style={{
        display: 'grid',
        gridTemplateColumns:
          'repeat(auto-fit, minmax(300px, 1fr))',
        gap: '20px'
      }}>

        {/* TABLA DE ORDENES RECIENTES */}
        <article
          className="card table-card"
          style={{ padding: '20px' }}
        >

          <div style={{
            display: 'flex',
            justifyContent: 'space-between',
            marginBottom: '15px'
          }}>

            <h3>Órdenes recientes</h3>

            <Link
              to="/workorders"
              style={{
                fontSize: '13px',
                color: '#3b82f6',
                textDecoration: 'none'
              }}
            >
              Ver todas
            </Link>

          </div>

          <div className="table-wrap">

            {loading ? (

              <p style={{
                padding: '20px',
                textAlign: 'center'
              }}>
                Cargando actividad...
              </p>

            ) : error ? (

              <p style={{
                padding: '20px',
                textAlign: 'center'
              }}>
                Información no disponible.
              </p>

            ) : recentOrders.length === 0 ? (

              <p style={{
                padding: '20px',
                textAlign: 'center'
              }}>
                No hay actividad reciente.
              </p>

            ) : (

              <table>

                <thead>
                  <tr>
                    <th>Orden</th>
                    <th>Cliente</th>
                    <th>Estado</th>
                    <th>Técnico</th>
                  </tr>
                </thead>

                <tbody>

                  {recentOrders.map(order => (

                    <tr key={order.id}>

                      <td>
                        <strong>OT-{order.id}</strong>
                      </td>

                      <td>
                        {order.clientName ||
                          order.client ||
                          'Sin información'}
                      </td>

                      <td>

                        <span className={`badge ${
                          getStatus(order) === 'CERRADA'
                            ? 'closed'
                            : 'warning'
                        }`}>

                          {order.status
                            ?.replaceAll('_', ' ') ||
                            'Sin estado'}

                        </span>

                      </td>

                      <td>
                        {order.technician ||
                          order.tech ||
                          'Sin asignar'}
                      </td>

                    </tr>

                  ))}

                </tbody>

              </table>

            )}

          </div>

        </article>

        {/* DISTRIBUCION REAL DE ESTADOS */}
        <article
          className="card"
          style={{ padding: '20px' }}
        >

          <h3 style={{ marginBottom: '15px' }}>
            Estado de la red
          </h3>

          <p style={{
            fontSize: '12px',
            color: '#64748b',
            marginBottom: '20px'
          }}>
            Distribución de órdenes por estado
          </p>

          {loading ? (

            <p>Cargando información...</p>

          ) : error ? (

            <p>Información no disponible.</p>

          ) : orders.length === 0 ? (

            <p>No hay órdenes registradas.</p>

          ) : (

            statusDistribution.map(item => {

              const percentage =
                (item.count / orders.length) * 100

              return (

                <div
                  key={item.status}
                  style={{ marginBottom: '18px' }}
                >

                  <div style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    fontSize: '13px',
                    marginBottom: '5px'
                  }}>

                    <span>{item.label}</span>

                    <b>
                      {item.count} ({percentage.toFixed(0)}%)
                    </b>

                  </div>

                  <div style={{
                    background: '#e2e8f0',
                    height: '8px',
                    borderRadius: '4px'
                  }}>

                    <div style={{
                      background: item.color,
                      width: `${percentage}%`,
                      height: '100%',
                      borderRadius: '4px'
                    }} />

                  </div>

                </div>

              )

            })

          )}

          <div style={{
            background: error ? '#fef2f2' : '#ecfdf5',
            padding: '12px',
            borderRadius: '8px',
            borderLeft: `4px solid ${
              error ? '#ef4444' : '#10b981'
            }`,
            fontSize: '12px',
            color: error ? '#991b1b' : '#047857'
          }}>

            <b>
              {loading
                ? 'Consultando sistema...'
                : error
                  ? 'Error de comunicación'
                  : 'Consulta de órdenes exitosa'}
            </b>

            {!loading && !error && (
              <p>
                Total de órdenes: {orders.length}
              </p>
            )}

          </div>

        </article>

      </div>

    </>
  )
}