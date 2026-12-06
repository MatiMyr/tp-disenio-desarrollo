'use client';

import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';

import Boton from '@/components/Boton';
import { CampoArea, CampoSelect, CampoTexto } from '@/components/Campo';
import Encabezado from '@/components/Encabezado';
import { ListaErrores } from '@/components/Mensaje';
import Modal from '@/components/Modal';
import { useConsultor } from '@/components/SesionConsultor';
import { api, mensajesDeError } from '@/lib/api';
import { iniciales } from '@/lib/sesion';

type CompetenciaDTO = { codigo: string; nombre: string };

const LARGO_CODIGO = 20;
const LARGO_NOMBRE = 100;
const LARGO_DESCRIPCION = 500;
/** Cantidad de posiciones que se ofrecen en el combo de Nro de orden. */
const MAXIMO_ORDEN = 10;

/** CU017: alta de factor. */
export default function PantallaAltaFactor() {
  const router = useRouter();
  const usuario = useConsultor();

  const [competencias, setCompetencias] = useState<CompetenciaDTO[]>([]);
  const [ocupados, setOcupados] = useState<number[]>([]);

  const [codigo, setCodigo] = useState('');
  const [nombre, setNombre] = useState('');
  const [descripcion, setDescripcion] = useState('');
  const [competencia, setCompetencia] = useState('');
  const [orden, setOrden] = useState('');

  const [errores, setErrores] = useState<string[]>([]);
  const [guardando, setGuardando] = useState(false);
  const [modal, setModal] = useState<'guardado' | 'cancelar' | null>(null);
  const [guardado, setGuardado] = useState('');

  useEffect(() => {
    api
      .get<CompetenciaDTO[]>('/factores/competencias')
      .then(setCompetencias)
      .catch((e) => setErrores(mensajesDeError(e)));
  }, []);

  /** Al cambiar de competencia se piden los órdenes que ya usa (flujo 2.C). */
  useEffect(() => {
    setOrden('');
    if (!competencia) {
      setOcupados([]);
      return;
    }
    api
      .get<number[]>(`/factores/competencias/${competencia}/ordenes-ocupados`)
      .then(setOcupados)
      .catch((e) => setErrores(mensajesDeError(e)));
  }, [competencia]);

  const tocado = Boolean(codigo || nombre || descripcion || competencia || orden);

  const opcionesOrden = Array.from({ length: MAXIMO_ORDEN }, (_, i) => i + 1)
    .filter((n) => !ocupados.includes(n))
    .map((n) => ({ valor: String(n), texto: String(n) }));

  async function aceptar() {
    setErrores([]);
    setGuardando(true);
    try {
      await api.post('/factores', {
        codigo,
        nombre,
        descripcion,
        codigoCompetencia: competencia,
        nroOrden: orden === '' ? null : Number(orden),
      });
      setGuardado(nombre.trim());
      setModal('guardado');
    } catch (e) {
      setErrores(mensajesDeError(e));
    } finally {
      setGuardando(false);
    }
  }

  function limpiar() {
    setCodigo('');
    setNombre('');
    setDescripcion('');
    setCompetencia('');
    setOrden('');
    setOcupados([]);
    setErrores([]);
    setModal(null);
  }

  function cancelar() {
    if (tocado) {
      setModal('cancelar');
    } else {
      router.push('/inicio');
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
          { texto: 'Dar de Alta Factor' },
        ]}
        usuario={usuario}
        inicialesUsuario={iniciales(usuario)}
      />
      <div className="content">
        <section className="panel grow">
          <div className="panel-head">Datos del Factor</div>
          <div className="panel-body tight">
            <div className="form-row">
              <CampoTexto
                etiqueta="Código"
                obligatorio
                maxLargo={LARGO_CODIGO}
                valor={codigo}
                onChange={setCodigo}
              />
              <CampoTexto
                etiqueta="Nombre"
                obligatorio
                ancho="wide"
                maxLargo={LARGO_NOMBRE}
                valor={nombre}
                onChange={setNombre}
              />
            </div>
            <div className="form-row">
              <CampoSelect
                etiqueta="Competencia"
                obligatorio
                valor={competencia}
                onChange={setCompetencia}
                opciones={competencias.map((c) => ({ valor: c.codigo, texto: c.nombre }))}
              />
              <CampoSelect
                etiqueta="Nro de orden"
                obligatorio
                valor={orden}
                onChange={setOrden}
                deshabilitado={!competencia}
                marcadorDeshabilitado="— Primero seleccione competencia —"
                opciones={opcionesOrden}
              />
            </div>
            <div className="form-row">
              <CampoArea
                etiqueta="Descripción"
                obligatorio
                ancho="full"
                filas={4}
                maxLargo={LARGO_DESCRIPCION}
                valor={descripcion}
                onChange={setDescripcion}
              />
            </div>
            <ListaErrores
              errores={errores}
              titulo="No se pudo dar de alta el factor:"
              onCerrar={() => setErrores([])}
            />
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

      {modal === 'guardado' && (
        <Modal
          titulo="¡Factor creado correctamente!"
          colorTitulo="var(--success)"
          centrado
          acciones={
            <>
              <Boton tipo="success" onClick={limpiar}>
                SÍ
              </Boton>
              <Boton onClick={() => router.push('/inicio')}>NO</Boton>
            </>
          }
        >
          El factor <strong>«{guardado}»</strong> se ha creado correctamente.
          <br />
          ¿Desea cargar otro?
        </Modal>
      )}

      {modal === 'cancelar' && (
        <Modal
          titulo="⚠ Confirmar Cancelación"
          colorTitulo="var(--warn)"
          acciones={
            <>
              <Boton onClick={() => setModal(null)}>No, Continuar</Boton>
              <Boton tipo="danger" onClick={() => router.push('/inicio')}>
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
