'use client';

import { useState } from 'react';
import { useRouter } from 'next/navigation';

import Boton from '@/components/Boton';
import { CampoArea, CampoTexto } from '@/components/Campo';
import Encabezado from '@/components/Encabezado';
import { ListaErrores } from '@/components/Mensaje';
import Modal from '@/components/Modal';
import { useConsultor } from '@/components/SesionConsultor';
import { api, mensajesDeError } from '@/lib/api';
import { iniciales } from '@/lib/sesion';

type Item = { orden: string; descripcion: string };

const LARGO_NOMBRE = 50;
const LARGO_DESCRIPCION = 200;
const LARGO_DESCRIPCION_ITEM = 200;
const MAXIMO_ITEMS = 10;

function itemsIniciales(): Item[] {
  return [
    { orden: '1', descripcion: '' },
    { orden: '2', descripcion: '' },
  ];
}

/** CU029: alta de opción de respuesta (nombre, descripción y lista de opciones). */
export default function PantallaAltaOpcionRespuesta() {
  const router = useRouter();
  const usuario = useConsultor();

  const [nombre, setNombre] = useState('');
  const [descripcion, setDescripcion] = useState('');
  const [items, setItems] = useState<Item[]>(itemsIniciales());

  const [errores, setErrores] = useState<string[]>([]);
  const [guardando, setGuardando] = useState(false);
  const [modal, setModal] = useState<'guardada' | 'cancelar' | null>(null);
  const [guardada, setGuardada] = useState('');
  const [tocado, setTocado] = useState(false);

  // El ingreso de datos literales es siempre en mayúsculas, sin importar <bloqmayús>
  function cambiarItem(indice: number, campo: keyof Item, valor: string) {
    const nuevo = campo === 'descripcion' ? valor.toUpperCase() : valor;
    setItems((previos) => previos.map((it, i) => (i === indice ? { ...it, [campo]: nuevo } : it)));
    setTocado(true);
  }

  function agregarItem() {
    setItems((previos) => [...previos, { orden: String(previos.length + 1), descripcion: '' }]);
    setTocado(true);
  }

  function quitarItem(indice: number) {
    setItems((previos) => previos.filter((_, i) => i !== indice));
    setTocado(true);
  }

  async function aceptar() {
    setErrores([]);
    setGuardando(true);
    try {
      await api.post('/plantillas', {
        nombre,
        descripcion,
        items: items.map((it) => ({ orden: Number(it.orden) || 0, descripcion: it.descripcion })),
      });
      setGuardada(nombre.trim());
      setModal('guardada');
    } catch (e) {
      setErrores(mensajesDeError(e));
    } finally {
      setGuardando(false);
    }
  }

  function limpiar() {
    setNombre('');
    setDescripcion('');
    setItems(itemsIniciales());
    setErrores([]);
    setModal(null);
    setTocado(false);
  }

  function cancelar() {
    if (tocado || nombre || descripcion) {
      setModal('cancelar');
    } else {
      router.push('/opciones');
    }
  }

  if (!usuario) {
    return <div className="cargando">Cargando…</div>;
  }

  return (
    <div className="pantalla">
      <Encabezado
        migas={[
          { texto: 'Inicio', ruta: '/inicio' },
          { texto: 'Opciones de Respuestas', ruta: '/opciones' },
          { texto: 'Dar de Alta Opción de Respuesta' },
        ]}
        usuario={usuario}
        inicialesUsuario={iniciales(usuario)}
      />
      <div className="content">
        <div className="two-col">
          <section className="panel grow">
            <div className="panel-head">Datos de la Opción de Respuesta</div>
            <div className="panel-body tight">
              <div className="form-row">
                <CampoTexto
                  etiqueta="Nombre"
                  obligatorio
                  ancho="full"
                  maxLargo={LARGO_NOMBRE}
                  valor={nombre}
                  onChange={(v) => {
                    setNombre(v.toUpperCase());
                    setTocado(true);
                  }}
                />
              </div>
              <div className="form-row">
                <CampoArea
                  etiqueta="Descripción"
                  obligatorio
                  ancho="full"
                  filas={3}
                  maxLargo={LARGO_DESCRIPCION}
                  valor={descripcion}
                  onChange={(v) => {
                    setDescripcion(v.toUpperCase());
                    setTocado(true);
                  }}
                />
              </div>
              <ListaErrores
                errores={errores}
                titulo="No se pudo dar de alta la opción de respuesta:"
                onCerrar={() => setErrores([])}
              />
            </div>
          </section>

          <section className="panel grow">
            <div className="panel-head">Lista de Opciones</div>
            <div className="panel-body tight">
              <div className="tbl-wrap">
                <table>
                  <thead>
                    <tr>
                      <th style={{ width: '90px' }}>Orden</th>
                      <th>Descripción</th>
                      <th style={{ width: '60px' }} />
                    </tr>
                  </thead>
                  <tbody>
                    {items.map((it, i) => (
                      <tr key={i}>
                        <td>
                          <input
                            className={`opt-input${it.orden ? ' filled' : ''}`}
                            value={it.orden}
                            onChange={(e) => cambiarItem(i, 'orden', e.target.value)}
                          />
                        </td>
                        <td>
                          <input
                            className={`opt-input${it.descripcion ? ' filled' : ''}`}
                            maxLength={LARGO_DESCRIPCION_ITEM}
                            value={it.descripcion}
                            onChange={(e) => cambiarItem(i, 'descripcion', e.target.value)}
                          />
                        </td>
                        <td style={{ textAlign: 'center' }}>
                          <Boton
                            tipo="danger"
                            chico
                            onClick={() => quitarItem(i)}
                            titulo="Quitar esta opción"
                          >
                            ✕
                          </Boton>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <div className="opt-foot">
                <Boton
                  chico
                  tipo="primary"
                  onClick={agregarItem}
                  deshabilitado={items.length >= MAXIMO_ITEMS}
                >
                  + Agregar opción
                </Boton>
                {items.length >= MAXIMO_ITEMS && (
                  <span className="tope">Máximo {MAXIMO_ITEMS} opciones</span>
                )}
              </div>
            </div>
            <div className="action-bar">
              <Boton
                tipo="primary"
                onClick={aceptar}
                deshabilitado={guardando}
                estilo={{ marginLeft: 'auto' }}
              >
                ✔ Aceptar
              </Boton>
              <Boton onClick={cancelar}>✕ Cancelar</Boton>
            </div>
          </section>
        </div>
      </div>

      {modal === 'guardada' && (
        <Modal
          titulo="¡Opción de respuesta creada correctamente!"
          colorTitulo="var(--success)"
          centrado
          acciones={
            <>
              <Boton tipo="success" onClick={limpiar}>
                SÍ
              </Boton>
              <Boton onClick={() => router.push('/opciones')}>NO</Boton>
            </>
          }
        >
          La opción <strong>«{guardada}»</strong> se ha creado correctamente.
          <br />
          ¿Desea cargar otra?
        </Modal>
      )}

      {modal === 'cancelar' && (
        <Modal
          titulo="⚠ Confirmar Cancelación"
          colorTitulo="var(--warn)"
          acciones={
            <>
              <Boton onClick={() => setModal(null)}>No, Continuar</Boton>
              <Boton tipo="danger" onClick={() => router.push('/opciones')}>
                Sí, Cancelar
              </Boton>
            </>
          }
        >
          ¿Está seguro de que desea cancelar? Los cambios no guardados se perderán.
        </Modal>
      )}
    </div>
  );
}
