'use client';

import { useState } from 'react';
import { useRouter } from 'next/navigation';

import Boton from '@/components/Boton';
import { CampoArea, CampoSelect, CampoTexto } from '@/components/Campo';
import Encabezado from '@/components/Encabezado';
import { ListaErrores } from '@/components/Mensaje';
import Modal from '@/components/Modal';
import { useConsultor } from '@/components/SesionConsultor';
import { api, mensajesDeError } from '@/lib/api';
import { iniciales } from '@/lib/sesion';

const LARGO_CODIGO = 20;
const LARGO_NOMBRE = 100;
const LARGO_DESCRIPCION = 500;

/** CU013: alta de competencia. */
export default function PantallaAltaCompetencia() {
  const router = useRouter();
  const usuario = useConsultor();

  const [codigo, setCodigo] = useState('');
  const [nombre, setNombre] = useState('');
  const [descripcion, setDescripcion] = useState('');
  const [tipo, setTipo] = useState('');

  const [errores, setErrores] = useState<string[]>([]);
  const [guardando, setGuardando] = useState(false);
  const [modal, setModal] = useState<'guardada' | 'cancelar' | null>(null);
  const [guardada, setGuardada] = useState('');

  async function aceptar() {
    setErrores([]);
    setGuardando(true);
    try {
      await api.post('/competencias', { codigo, nombre, descripcion, tipo });
      setGuardada(nombre.trim());
      setModal('guardada');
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
    setTipo('');
    setErrores([]);
    setModal(null);
  }

  function cancelar() {
    if (codigo || nombre || descripcion) {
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
        migas={[{ texto: 'Inicio', ruta: '/inicio' }, { texto: 'Dar de Alta Competencia' }]}
        usuario={usuario}
        inicialesUsuario={iniciales(usuario)}
      />
      <div className="content">
        <section className="panel grow">
          <div className="panel-head">Datos de la Competencia</div>
          <div className="panel-body tight">
            <div className="form-row">
              <CampoTexto
                etiqueta="Código"
                obligatorio
                maxLargo={LARGO_CODIGO}
                valor={codigo}
                onChange={setCodigo}
              />
              <CampoSelect
                etiqueta="Tipo"
                valor={tipo}
                onChange={setTipo}
                marcador="Técnica (por defecto)"
                opciones={[
                  { valor: 'TECNICA', texto: 'Técnica' },
                  { valor: 'ACTITUDINAL', texto: 'Actitudinal' },
                ]}
              />
            </div>
            <div className="form-row">
              <CampoTexto
                etiqueta="Nombre"
                obligatorio
                ancho="full"
                maxLargo={LARGO_NOMBRE}
                valor={nombre}
                onChange={setNombre}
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
              titulo="No se pudo dar de alta la competencia:"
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

      {modal === 'guardada' && (
        <Modal
          titulo="¡Competencia creada correctamente!"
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
          La competencia <strong>«{guardada}»</strong> se ha creado correctamente.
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
