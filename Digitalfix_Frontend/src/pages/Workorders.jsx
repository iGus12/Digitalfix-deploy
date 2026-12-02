import { useMemo, useState, useEffect, useCallback } from 'react'
import { Plus, Search, SlidersHorizontal, X, RefreshCw } from 'lucide-react'
import { useMsal } from '@azure/msal-react'
import { api } from '../services/api'

const STATUS_OPTIONS = [
  'CREADA',
  'ASIGNADA',
  'EN_DESPLAZAMIENTO',
  'EN_EJECUCION',
  'CERRADA',
  'CANCELADA'
]

const STATUS_COLORS = {
  CREADA: ['#e0f2fe', '#0369a1'],
  ASIGNADA: ['#ede9fe', '#6d28d9'],
  EN_DESPLAZAMIENTO: ['#cffafe', '#0e7490'],
  EN_EJECUCION: ['#fef3c7', '#b45309'],
  CERRADA: ['#d1fae5', '#047857'],
  CANCELADA: ['#fee2e2', '#b91c1c']
}

const INITIAL_FORM = {
  clientName: '',
  description: '',
  address: '',
  technician: ''
}

export default function Workorders() {

  const { instance, accounts } = useMsal()

  const account =
    instance.getActiveAccount() || accounts[0]

  const accountId = account?.homeAccountId
  const tenantId = account?.tenantId

  const roles =
    (account?.idTokenClaims?.roles || [])
      .map(role => role.toUpperCase())

  const canCreate =
    roles.includes('ADMIN') ||
    roles.includes('CLIENTE')

  const canUpdate =
    roles.includes('ADMIN') ||
    roles.includes('SUPERVISOR')

  const [orders, setOrders] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  const [q, setQ] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [showFilters, setShowFilters] = useState(false)

  const [show, setShow] = useState(false)
  const [form, setForm] = useState(INITIAL_FORM)
  const [saving, setSaving] = useState(false)

  const [editingOrder, setEditingOrder] = useState(null)
  const [newStatus, setNewStatus] = useState('')

  // OBTENER TOKEN DE MICROSOFT ENTRA ID
  const getToken = useCallback(async () => {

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

    return response.accessToken

  }, [instance, accountId, tenantId])

  // CONSULTAR ORDENES REALES
  const fetchWorkOrders = useCallback(async () => {

    setLoading(true)
    setError('')

    try {

      const token = await getToken()
      const data = await api.getWorkorders(token)

      if (!Array.isArray(data)) {
        throw new Error('Respuesta de órdenes inválida')
      }

      setOrders(data)

    } catch (err) {

      console.error('Error al cargar órdenes:', err)

      setError('No fue posible cargar las órdenes de trabajo.')

    } finally {

      setLoading(false)

    }

  }, [getToken])

  useEffect(() => {

    if (accountId) {
      fetchWorkOrders()
    } else {
      setLoading(false)
    }

  }, [accountId, fetchWorkOrders])

  // FILTRAR ORDENES
  const filtered = useMemo(() => {

    return orders.filter(order => {

      const matchesSearch =
        Object.values(order)
          .join(' ')
          .toLowerCase()
          .includes(q.toLowerCase())

      const matchesStatus =
        !statusFilter ||
        order.status?.toUpperCase() === statusFilter

      return matchesSearch && matchesStatus

    })

  }, [orders, q, statusFilter])

  // CREAR ORDEN DE TRABAJO
  const create = async (e) => {

    e.preventDefault()

    if (!canCreate || saving) return

    setSaving(true)
    setError('')
    setSuccess('')

    try {

      const token = await getToken()

      const payload = {
        clientName: form.clientName,
        description: form.description,
        address: form.address,
        technician: form.technician || 'Sin asignar',
        status: 'CREADA'
      }

      await api.createWorkorder(payload, token)

      setShow(false)
      setForm(INITIAL_FORM)

      setSuccess(
        'Orden de trabajo creada correctamente.'
      )

      await fetchWorkOrders()

    } catch (err) {

      console.error('Error al crear orden:', err)

      setError(
        'No fue posible crear la orden de trabajo.'
      )

    } finally {

      setSaving(false)

    }
  }

  // ABRIR MODAL DE ACTUALIZACION
  const openStatusModal = (order) => {

    if (!canUpdate) return

    setEditingOrder(order)
    setNewStatus(order.status?.toUpperCase() || 'CREADA')
    setError('')
    setSuccess('')
  }

  // ACTUALIZAR ESTADO DE LA ORDEN
  const updateOrderStatus = async (e) => {

    e.preventDefault()

    if (!canUpdate || !editingOrder || saving) return

    setSaving(true)
    setError('')
    setSuccess('')

    try {

      const token = await getToken()

      await api.updateStatus(
        editingOrder.id,
        newStatus,
        token
      )

      setSuccess(
        `Orden OT-${editingOrder.id} actualizada correctamente.`
      )

      setEditingOrder(null)
      setNewStatus('')

      await fetchWorkOrders()

    } catch (err) {

      console.error('Error al actualizar orden:', err)

      setError(
        'No fue posible actualizar el estado de la orden.'
      )

    } finally {

      setSaving(false)

    }
  }

  // MOSTRAR ESTADO CON COLORES
  const renderStatus = (value) => {

    const status = value?.toUpperCase() || 'SIN_ESTADO'

    const [backgroundColor, color] =
      STATUS_COLORS[status] || ['#e2e8f0', '#475569']

    return (
      <span style={{
        backgroundColor,
        color,
        padding: '4px 10px',
        borderRadius: '6px',
        fontSize: '12px',
        fontWeight: '600',
        display: 'inline-block'
      }}>
        {status.replaceAll('_', ' ')}
      </span>
    )
  }

  return (
    <>

      <div className="page-heading">

        <div>
          <span className="eyebrow">
            GESTIÓN DE ÓRDENES
          </span>

          <h1>Órdenes de trabajo</h1>

          <p>
            Crea, asigna, actualiza y consulta
            trabajos de mantención.
          </p>
        </div>

        {canCreate && (
          <button
            className="btn primary"
            onClick={() => {
              setError('')
              setSuccess('')
              setShow(true)
            }}
          >
            <Plus size={17}/>
            Nueva orden
          </button>
        )}

      </div>

      {/* MENSAJES DEL SISTEMA */}
      {success && (
        <div
          role="status"
          style={{
            background: '#d1fae5',
            color: '#047857',
            padding: '12px 16px',
            borderRadius: '8px',
            marginBottom: '15px'
          }}
        >
          {success}
        </div>
      )}

      {error && (
        <div
          role="alert"
          style={{
            background: '#fee2e2',
            color: '#b91c1c',
            padding: '12px 16px',
            borderRadius: '8px',
            marginBottom: '15px'
          }}
        >
          {error}
        </div>
      )}

      <article className="card table-card">

        <div
          className="toolbar"
          style={{ flexWrap: 'wrap' }}
        >

          <div className="search">
            <Search size={18}/>

            <input
              placeholder="Buscar por orden, cliente o servicio..."
              value={q}
              onChange={e => setQ(e.target.value)}
            />
          </div>

          <button
            className="btn secondary"
            onClick={() => setShowFilters(value => !value)}
          >
            <SlidersHorizontal size={17}/>
            Filtros
          </button>

          <button
            className="btn secondary"
            disabled={loading}
            onClick={fetchWorkOrders}
          >
            <RefreshCw size={17}/>
            Actualizar
          </button>

        </div>

        {/* FILTRO POR ESTADO */}
        {showFilters && (

          <div style={{
            display: 'flex',
            alignItems: 'center',
            flexWrap: 'wrap',
            gap: '12px',
            padding: '15px'
          }}>

            <label>Estado:</label>

            <select
              value={statusFilter}
              onChange={e => setStatusFilter(e.target.value)}
              style={{
                padding: '8px 12px',
                borderRadius: '6px',
                border: '1px solid #cbd5e1'
              }}
            >

              <option value="">
                Todos los estados
              </option>

              {STATUS_OPTIONS.map(status => (

                <option key={status} value={status}>
                  {status.replaceAll('_', ' ')}
                </option>

              ))}

            </select>

            <button
              className="btn secondary"
              onClick={() => {
                setStatusFilter('')
                setQ('')
              }}
            >
              Limpiar filtros
            </button>

          </div>

        )}

        <div className="table-wrap">

          {loading ? (

            <p style={{
              padding: '20px',
              textAlign: 'center'
            }}>
              Cargando órdenes desde Oracle XE...
            </p>

          ) : filtered.length === 0 ? (

            <p style={{
              padding: '20px',
              textAlign: 'center'
            }}>
              {error
                ? 'No se pudieron consultar las órdenes.'
                : 'No hay órdenes para mostrar.'}
            </p>

          ) : (

            <table>

              <thead>
                <tr>
                  <th>Orden</th>
                  <th>Cliente</th>
                  <th>Servicio / Descripción</th>
                  <th>Dirección</th>
                  <th>Estado</th>
                  <th>Técnico</th>
                  <th>Creación</th>

                  {canUpdate && (
                    <th>Acciones</th>
                  )}

                </tr>
              </thead>

              <tbody>

                {filtered.map(order => (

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
                      {order.description ||
                        order.service ||
                        'Sin descripción'}
                    </td>

                    <td>
                      {order.address || 'Sin dirección'}
                    </td>

                    <td>
                      {renderStatus(order.status)}
                    </td>

                    <td>
                      {order.technician ||
                        order.tech ||
                        'Sin asignar'}
                    </td>

                    <td>
                      {order.createdAt
                        ? new Date(order.createdAt)
                            .toLocaleString('es-CL')
                        : 'Sin fecha'}
                    </td>

                    {canUpdate && (

                      <td>

                        <button
                          className="btn secondary"
                          onClick={() =>
                            openStatusModal(order)
                          }
                        >
                          Cambiar estado
                        </button>

                      </td>

                    )}

                  </tr>

                ))}

              </tbody>

            </table>

          )}

        </div>

      </article>

      {/* MODAL CREAR ORDEN */}
      {show && canCreate && (

        <div className="modal-backdrop">

          <form
            className="modal card"
            onSubmit={create}
          >

            <div className="section-title">

              <div>
                <h2>Nueva orden</h2>

                <p>
                  Registra un trabajo de mantención.
                </p>
              </div>

              <button
                type="button"
                className="icon-button"
                disabled={saving}
                onClick={() => setShow(false)}
              >
                <X/>
              </button>

            </div>

            {error && (
              <p style={{ color: '#b91c1c' }}>
                {error}
              </p>
            )}

            <label>
              Cliente

              <input
                required
                placeholder="Ej. Comercial Vega"
                value={form.clientName}
                onChange={e => setForm({
                  ...form,
                  clientName: e.target.value
                })}
              />
            </label>

            <label>
              Servicio / Descripción

              <input
                required
                placeholder="Ej. Falla en el tablero"
                value={form.description}
                onChange={e => setForm({
                  ...form,
                  description: e.target.value
                })}
              />
            </label>

            <label>
              Dirección

              <input
                required
                placeholder="Ej. Ñuñoa, Santiago"
                value={form.address}
                onChange={e => setForm({
                  ...form,
                  address: e.target.value
                })}
              />
            </label>

            <label>
              Técnico asignado

              <input
                placeholder="Ej. J. Morales"
                value={form.technician}
                onChange={e => setForm({
                  ...form,
                  technician: e.target.value
                })}
              />
            </label>

            <div className="modal-actions">

              <button
                type="button"
                className="btn secondary"
                disabled={saving}
                onClick={() => setShow(false)}
              >
                Cancelar
              </button>

              <button
                type="submit"
                className="btn primary"
                disabled={saving}
              >
                {saving ? 'Guardando...' : 'Crear orden'}
              </button>

            </div>

          </form>

        </div>

      )}

      {/* MODAL ACTUALIZAR ESTADO */}
      {editingOrder && canUpdate && (

        <div className="modal-backdrop">

          <form
            className="modal card"
            onSubmit={updateOrderStatus}
          >

            <div className="section-title">

              <div>

                <h2>
                  Actualizar orden OT-{editingOrder.id}
                </h2>

                <p>
                  Modifica el estado de la orden de trabajo.
                </p>

              </div>

              <button
                type="button"
                className="icon-button"
                disabled={saving}
                onClick={() => setEditingOrder(null)}
              >
                <X/>
              </button>

            </div>

            {error && (
              <p style={{ color: '#b91c1c' }}>
                {error}
              </p>
            )}

            <p>
              <strong>Cliente:</strong>{' '}
              {editingOrder.clientName || 'Sin información'}
            </p>

            <p>
              <strong>Servicio:</strong>{' '}
              {editingOrder.description || 'Sin descripción'}
            </p>

            <div>
              <strong>Estado actual: </strong>

              {renderStatus(editingOrder.status)}
            </div>

            <label>
              Nuevo estado

              <select
                required
                value={newStatus}
                onChange={e => setNewStatus(e.target.value)}
                style={{
                  width: '100%',
                  padding: '10px',
                  borderRadius: '8px',
                  border: '1px solid #cbd5e1'
                }}
              >

                {STATUS_OPTIONS.map(status => (

                  <option
                    key={status}
                    value={status}
                  >
                    {status.replaceAll('_', ' ')}
                  </option>

                ))}

              </select>
            </label>

            {newStatus === 'CERRADA' && (

              <div style={{
                background: '#d1fae5',
                color: '#047857',
                padding: '12px',
                borderRadius: '8px'
              }}>
                La orden quedará registrada como cerrada.
              </div>

            )}

            <div className="modal-actions">

              <button
                type="button"
                className="btn secondary"
                disabled={saving}
                onClick={() => setEditingOrder(null)}
              >
                Cancelar
              </button>

              <button
                type="submit"
                className="btn primary"
                disabled={
                  saving ||
                  newStatus === editingOrder.status?.toUpperCase()
                }
              >
                {saving ? 'Guardando...' : 'Guardar estado'}
              </button>

            </div>

          </form>

        </div>

      )}

    </>
  )
}