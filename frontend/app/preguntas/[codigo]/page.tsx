'use client';

import { useEffect, useState } from 'react';
import { useParams, useRouter } from 'next/navigation';

import Boton from '@/components/Boton';
import { CampoArea, CampoTexto } from '@/components/Campo';
import Encabezado from '@/components/Encabezado';
import { ListaErrores } from '@/components/Mensaje';
import Modal from '@/components/Modal';
import { useConsultor } from '@/components/SesionConsultor';
import { api, mensajesDeError } from '@/lib/api';
import { iniciales } from '@/lib/sesion';

type CompetenciaDTO = { codigo: string; nombre: string };
type FactorDTO = { codigo: string; nombre: string; nombreCompetencia: string };
type OpcionDTO = { orden: number; descripcion: string; ponderacion: number };
type PreguntaDetalleDTO = {
  codigo: string;
  nombrePregunta: string;
  enunciado: string;
  descripcion: string | null;
  codigoCompetencia: string;
  codigoFactor: string;
  opciones: OpcionDTO[];
};

const LARGO_NOMBRE = 40;
const LARGO_ENUNCIADO = 255;
const LARGO_DESCRIPCION = 255;

function aNumero(valor: string): number | null {
  const limpio = valor.replace(',', '.').trim();
  if (limpio === '') {
    return null;
  }
  const numero = Number(limpio);
  return Number.isNaN(numero) ? null : numero;
}

/**
 * CU022: modificar pregunta. Competencia, factor, orden y descripción de las
 * opciones son de solo lectura; solo se editan los textos y las ponderaciones.
 */
export default function PantallaModificarPregunta() {
  const router = useRouter();
  const { codigo } = useParams<{ codigo: string }>();
  const usuario = useConsultor();

  const [competencia, setCompetencia] = useState('');
  const [factor, setFactor] = useState('');
  const [nombre, setNombre] = useState('');
  const [enunciado, setEnunciado] = useState('');
  const [descripcion, setDescripcion] = useState('');
  const [opciones, setOpciones] = useState<{ orden: number; descripcion: string; ponderacion: string }[]>([]);

  const [cargada, setCargada] = useState(false);
  const [errores, setErrores] = useState<string[]>([]);
  const [guardando, setGuardando] = useState(false);
  const [modal, setModal] = useState<'exito' | 'cancelar' | null>(null);
  const [tocado, setTocado] = useState(false);

  useEffect(() => {
    async function cargar() {
      try {
        const datos = await api.get<PreguntaDetalleDTO>(`/preguntas/${codigo}`);
        const competencias = await api.get<CompetenciaDTO[]>('/preguntas/competencias');
        const factores = await api.get<FactorDTO[]>(
          `/preguntas/competencias/${datos.codigoCompetencia}/factores`,
        );
        setCompetencia(competencias.find((c) => c.codigo === datos.codigoCompetencia)?.nombre ?? '');
        setFactor(factores.find((f) => f.codigo === datos.codigoFactor)?.nombre ?? '');
        setNombre(datos.nombrePregunta);
        setEnunciado(datos.enunciado);
        setDescripcion(datos.descripcion ?? '');
        setOpciones(
          [...datos.opciones]
            .sort((a, b) => a.orden - b.orden)
            .map((o) => ({ orden: o.orden, descripcion: o.descripcion, ponderacion: String(o.ponderacion) })),
        );
        setCargada(true);
      } catch (e) {
        setErrores(mensajesDeError(e));
      }
    }
    cargar();
  }, [codigo]);

  const suma = opciones.reduce((total, o) => total + (aNumero(o.ponderacion) ?? 0), 0);
  const sumaOk = Math.abs(suma - 10) < 0.001;

  function cambiarPonderacion(indice: number, valor: string) {
    setOpciones((previas) => previas.map((o, i) => (i === indice ? { ...o, ponderacion: valor } : o)));
    setTocado(true);
  }

  async function aceptar() {
    setErrores([]);
    setGuardando(true);
    try {
      await api.put(`/preguntas/${codigo}`, {
        nombrePregunta: nombre,
        enunciado,
        descripcion,
        opciones: opciones.map((o) => ({
          orden: o.orden,
          descripcion: o.descripcion,
          ponderacion: aNumero(o.ponderacion),
        })),
      });
      setModal('exito');
    } catch (e) {
      setErrores(mensajesDeError(e));
    } finally {
      setGuardando(false);
    }
  }

  function cancelar() {
    if (tocado) {
      setModal('cancelar');
    } else {
      router.push('/preguntas');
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
          { texto: 'Preguntas', ruta: '/preguntas' },
          { texto: 'Modificar Pregunta' },
        ]}
        usuario={usuario}
        inicialesUsuario={iniciales(usuario)}
      />
      <div className="content">
        <div className="two-col">
          <section className="panel grow">
            <div className="panel-head">Datos de la Pregunta</div>
            <div className="panel-body tight">
              <div className="form-row">
                <CampoTexto etiqueta="Competencia" valor={competencia} onChange={() => undefined} deshabilitado />
                <CampoTexto etiqueta="Factor" valor={factor} onChange={() => undefined} deshabilitado />
              </div>
              <div className="form-row">
                <CampoTexto
                  etiqueta="Nombre de Pregunta"
                  obligatorio
                  ancho="full"
                  maxLargo={LARGO_NOMBRE}
                  valor={nombre}
                  deshabilitado={!cargada}
                  onChange={(v) => {
                    setNombre(v);
                    setTocado(true);
                  }}
                />
              </div>
              <div className="form-row">
                <CampoArea
                  etiqueta="Pregunta"
                  obligatorio
                  ancho="full"
                  filas={3}
                  maxLargo={LARGO_ENUNCIADO}
                  valor={enunciado}
                  onChange={(v) => {
                    setEnunciado(v);
                    setTocado(true);
                  }}
                />
              </div>
              <div className="form-row">
                <CampoArea
                  etiqueta="Descripción"
                  opcional
                  ancho="full"
                  filas={2}
                  maxLargo={LARGO_DESCRIPCION}
                  valor={descripcion}
                  onChange={(v) => {
                    setDescripcion(v);
                    setTocado(true);
                  }}
                />
              </div>
              <ListaErrores
                errores={errores}
                titulo="No se pudo modificar la pregunta:"
                onCerrar={() => setErrores([])}
              />
            </div>
          </section>

          <section className="panel grow">
            <div className="panel-head">Opciones de Respuesta</div>
            <div className="panel-body tight">
              <div className="tbl-wrap">
                <table>
                  <thead>
                    <tr>
                      <th style={{ width: '90px' }}>Orden</th>
                      <th>Descripción</th>
                      <th style={{ width: '130px' }}>
                        Ponderación <span className="req-mark">*</span>
                      </th>
                    </tr>
                  </thead>
                  <tbody>
                    {opciones.map((o, i) => (
                      <tr key={o.orden}>
                        <td>{o.orden}</td>
                        <td>{o.descripcion}</td>
                        <td>
                          <input
                            className={`opt-input${o.ponderacion ? ' filled' : ''}`}
                            placeholder="0"
                            value={o.ponderacion}
                            onChange={(e) => cambiarPonderacion(i, e.target.value)}
                          />
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <div className="opt-foot">
                <span>
                  Suma actual:{' '}
                  <span className={`sum ${sumaOk ? 'ok' : 'bad'}`}>
                    {Math.round(suma * 100) / 100} / 10 {sumaOk ? '✓' : '✗'}
                  </span>
                </span>
              </div>
            </div>
            <div className="action-bar">
              <Boton
                tipo="primary"
                onClick={aceptar}
                deshabilitado={guardando || !cargada}
                estilo={{ marginLeft: 'auto' }}
              >
                ✔ Aceptar
              </Boton>
              <Boton onClick={cancelar}>✕ Cancelar</Boton>
            </div>
          </section>
        </div>
      </div>

      {modal === 'exito' && (
        <Modal
          titulo="La operación ha culminado con éxito"
          colorTitulo="var(--success)"
          centrado
          acciones={
            <Boton tipo="success" onClick={() => router.push('/preguntas')}>
              Aceptar
            </Boton>
          }
        >
          Los datos de la pregunta <strong>«{nombre.trim()}»</strong> fueron modificados.
        </Modal>
      )}

      {modal === 'cancelar' && (
        <Modal
          titulo="⚠ Confirmar Cancelación"
          colorTitulo="var(--warn)"
          acciones={
            <>
              <Boton onClick={() => setModal(null)}>No, Continuar</Boton>
              <Boton tipo="danger" onClick={() => router.push('/preguntas')}>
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
