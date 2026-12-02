
import { useEffect, useState } from 'react'
import { Search, ShieldCheck, User, Clock3, RefreshCw } from 'lucide-react'
import { useMsal } from '@azure/msal-react'
import { api } from '../services/api'

export default function Audit() {

  const { instance, accounts } = useMsal()

  const account =
    instance.getActiveAccount() || accounts[0]

  const accountId = account?.homeAccountId
  const tenantId = account?.tenantId

  const [events, setEvents] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const [usuario, setUsuario] = useState('')
  const [ordenId, setOrdenId] = useState('')
  const [tipoEvento, setTipoEvento] = useState('')
  const [fecha, setFecha] = useState('')

  const [pagina, setPagina] = useState(0)
  const [refresh, setRefresh] = useState(0)

  const tamano = 20

  // CONSULTAR EVENTOS REALES DE AUDITORIA
  useEffect(() => {

    let active = true

    const fetchAudit = async () => {

      setLoading(true)
      setError('')

      try {

        const currentAccount = instance.getAllAccounts().find(
          item => item.homeAccountId === accountId && item.tenantId === tenantId
        )

        if (!currentAccount) {
          throw new Error('No hay una cuenta autenticada disponible')
        }

        const response = await instance.acquireTokenSilent({
          scopes: [
            import.meta.env.VITE_AZURE_API_SCOPE ||
            `${import.meta.env.VITE_AZURE_CLIENT_ID}/.default`
          ],
          account: currentAccount
        })

        if (!active) return

        const token = response.accessToken

        let data

        if (ordenId.trim()) {

          // CONSULTAR HISTORIAL DE UNA ORDEN
          data = await api.getOrderTimeline(
            ordenId.trim(),
            token
          )

        } else {

          // CONSULTAR EVENTOS GENERALES
          const params = {
            usuario: usuario.trim(),
            tipoEvento,
            pagina,
            tamano
          }

          if (fecha) {

            const inicio = new Date(
              `${fecha}T00:00:00`
            )

            const fin = new Date(
              `${fecha}T23:59:59.999`
            )

            params.desde = inicio.toISOString()
            params.hasta = fin.toISOString()
          }

          data = await api.getAudit(token, params)
        }

        if (!Array.isArray(data)) {
          throw new Error('Respuesta de auditoría inválida')
        }

        if (active) {
          setEvents(data)
        }

      } catch (err) {

        console.error(
          'Error al cargar auditoría:',
          err
        )

        if (active) {
          setError(
            'No fue posible cargar los eventos de auditoría.'
          )
          setEvents([])
        }

      } finally {

        if (active) {
          setLoading(false)
        }
      }
    }

    if (accountId) {
      fetchAudit()
    } else {
      setEvents([])
      setError('No hay una cuenta autenticada disponible.')
      setLoading(false)
    }

    return () => {
      active = false
    }

  }, [
    instance,
    accountId,
    tenantId,
    usuario,
    ordenId,
    tipoEvento,
    fecha,
    pagina,
    refresh
  ])

  // FORMATEAR FECHA Y HORA
  const formatDate = (value) => {

    if (!value) return 'Sin fecha'

    const date = new Date(value)

    if (Number.isNaN(date.getTime())) {
      return 'Fecha inválida'
    }

    return date.toLocaleString('es-CL', {
      dateStyle: 'short',
      timeStyle: 'medium'
    })
  }

  // TRADUCIR TIPOS DE EVENTOS
  const eventLabel = (type) => {

    const labels = {
      ORDER_CREATED: 'Orden creada',
      ORDER_STATUS_UPDATED: 'Estado actualizado',
      ORDER_CLOSED: 'Orden cerrada',
      ORDER_ASSIGNED: 'Orden asignada',
      ORDER_CANCELLED: 'Orden cancelada'
    }

    return labels[type] ||
      type?.replaceAll('_', ' ') ||
      'Evento'
  }

  // LIMPIAR FILTROS
  const clearFilters = () => {

    setUsuario('')
    setOrdenId('')
    setTipoEvento('')
    setFecha('')
    setPagina(0)
    setRefresh(value => value + 1)
  }

  return (
    <>

      <div className="page-heading">

        <div>
          <span className="eyebrow">
            AUDITORÍA
          </span>

          <h1>Timeline de eventos</h1>

          <p>
            Trazabilidad de quién hizo qué y cuándo,
            mediante eventos de Kafka.
          </p>
        </div>

      </div>

      <article className="card">

        {/* FILTROS DE BUSQUEDA */}
        <div
          className="toolbar"
          style={{
            flexWrap: 'wrap',
            gap: '12px'
          }}
        >

          <div className="search">

            <Search size={18} />

            <input
              placeholder="Buscar usuario..."
              value={usuario}
              disabled={Boolean(ordenId.trim())}
              onChange={e => {
                setUsuario(e.target.value)
                setPagina(0)
              }}
            />

          </div>

          <div className="search">

            <Search size={18} />

            <input
              placeholder="ID de la orden..."
              value={ordenId}
              onChange={e => {
                setOrdenId(e.target.value)
                setPagina(0)
              }}
            />

          </div>

          <select
            value={tipoEvento}
            disabled={Boolean(ordenId.trim())}
            onChange={e => {
              setTipoEvento(e.target.value)
              setPagina(0)
            }}
            style={{
              padding: '10px',
              borderRadius: '8px',
              border: '1px solid #cbd5e1'
            }}
          >

            <option value="">
              Todos los eventos
            </option>

            <option value="ORDER_CREATED">
              Orden creada
            </option>

            <option value="ORDER_STATUS_UPDATED">
              Estado actualizado
            </option>

            <option value="ORDER_CLOSED">
              Orden cerrada
            </option>

          </select>

          <input
            type="date"
            className="date-input"
            value={fecha}
            disabled={Boolean(ordenId.trim())}
            onChange={e => {
              setFecha(e.target.value)
              setPagina(0)
            }}
          />

          <button
            onClick={() => setRefresh(value => value + 1)}
            disabled={loading}
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: '6px',
              padding: '10px 14px',
              border: 'none',
              borderRadius: '8px',
              background: '#3b82f6',
              color: 'white',
              cursor: 'pointer'
            }}
          >

            <RefreshCw size={16} />

            Actualizar

          </button>

          <button
            onClick={clearFilters}
            style={{
              padding: '10px 14px',
              borderRadius: '8px',
              border: '1px solid #cbd5e1',
              background: 'transparent',
              cursor: 'pointer'
            }}
          >
            Limpiar filtros
          </button>

        </div>

        {/* INFORMACION DE RESULTADOS */}
        {!loading && !error && (

          <div style={{
            padding: '12px 0',
            fontSize: '13px',
            color: '#64748b'
          }}>

            {events.length} eventos encontrados

            {ordenId.trim() &&
              ` para la orden ${ordenId.trim()}`}

          </div>

        )}

        {/* ESTADO DE CARGA */}
        {loading && (

          <p style={{ padding: '20px' }}>
            Cargando eventos de auditoría...
          </p>

        )}

        {/* MENSAJE DE ERROR */}
        {error && (

          <div
            role="alert"
            style={{
              padding: '15px',
              background: '#fef2f2',
              color: '#b91c1c',
              borderRadius: '8px'
            }}
          >
            {error}
          </div>

        )}

        {/* SIN EVENTOS */}
        {!loading && !error && events.length === 0 && (

          <div style={{
            textAlign: 'center',
            padding: '35px',
            color: '#64748b'
          }}>

            <ShieldCheck size={35} />

            <h3>No hay eventos registrados</h3>

            <p>
              Los eventos aparecerán cuando se procesen
              las acciones de las órdenes de trabajo.
            </p>

          </div>

        )}

        {/* TIMELINE REAL DE AUDITORIA */}
        {!loading && !error && (

          <div className="timeline">

            {events.map(event => (

              <div
                className="timeline-item"
                key={event.id ?? event.eventoId}
              >

                <div className="timeline-dot">

                  <ShieldCheck size={16} />

                </div>

                <div className="timeline-body">

                  <div className="timeline-top">

                    <strong>
                      {eventLabel(event.tipoEvento)}
                    </strong>

                    <span>
                      <Clock3 size={14} />
                      {formatDate(event.fecha)}
                    </span>

                  </div>

                  <p>
                    Orden #{event.ordenId}
                    {' — '}
                    {event.detalle}
                  </p>

                  <div
                    className="event-meta"
                    style={{ flexWrap: 'wrap' }}
                  >

                    <span>
                      <User size={14} />
                      {event.usuario}
                    </span>

                    <span>
                      Rol: {event.rol || 'Sin rol'}
                    </span>

                    <span>
                      Origen: {event.origen}
                    </span>

                    <code style={{
                      overflowWrap: 'anywhere'
                    }}>
                      {event.eventoId}
                    </code>

                  </div>

                </div>

              </div>

            ))}

          </div>

        )}

        {/* PAGINACION */}
        {!loading && !error && !ordenId.trim() && (

          <div style={{
            display: 'flex',
            justifyContent: 'center',
            alignItems: 'center',
            gap: '15px',
            marginTop: '20px'
          }}>

            <button
              disabled={pagina === 0}
              onClick={() => setPagina(value => value - 1)}
              style={{
                padding: '8px 14px',
                borderRadius: '6px',
                border: '1px solid #cbd5e1'
              }}
            >
              Anterior
            </button>

            <span>
              Página {pagina + 1}
            </span>

            <button
              disabled={events.length < tamano}
              onClick={() => setPagina(value => value + 1)}
              style={{
                padding: '8px 14px',
                borderRadius: '6px',
                border: '1px solid #cbd5e1'
              }}
            >
              Siguiente
            </button>

          </div>

        )}

      </article>

    </>
  )
}
