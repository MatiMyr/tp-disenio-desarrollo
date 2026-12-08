'use client';

import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';

import Boton from '@/components/Boton';
import { CampoArea, CampoSelect, CampoTexto } from '@/components/Campo';
import Encabezado from '@/components/Encabezado';
import Mensaje, { ListaErrores } from '@/components/Mensaje';
import Modal from '@/components/Modal';
import { useConsultor } from '@/components/SesionConsultor';
import { api, mensajesDeError } from '@/lib/api';
import { iniciales } from '@/lib/sesion';

type CompetenciaDTO = { codigo: string; nombre: string };
type Requerida = { codigo: string; ponderacion: string };

const LARGO_CODIGO = 20;
const LARGO_NOMBRE = 100;
const LARGO_DESCRIPCION = 500;
const LARGO_EMPRESA = 100;

function aNumero(valor: string): number | null {
  const limpio = valor.replace(',', '.').trim();
  if (limpio === '') {
    return null;
  }
  const numero = Number(limpio);
  return Number.isNaN(numero) ? null : numero;
}

/** CU009: alta de puesto con sus características (competencias y ponderación deseada). */
export default function PantallaAltaPuesto() {
  const router = useRouter();
  const usuario = useConsultor();

  const [competencias, setCompetencias] = useState<CompetenciaDTO[]>([]);
  const [codigo, setCodigo] = useState('');
  const [nombre, setNombre] = useState('');
  const [descripcion, setDescripcion] = useState('');
  const [empresa, setEmpresa] = useState('');
  const [requeridas, setRequeridas] = useState<Requerida[]>([{ codigo: '', ponderacion: '' }]);

  const [errores, setErrores] = useState<string[]>([]);
  const [guardando, setGuardando] = useState(false);
  const [modal, setModal] = useState<'guardado' | 'cancelar' | null>(null);
  const [guardado, setGuardado] = useState('');

  useEffect(() => {
    api
      .get<CompetenciaDTO[]>('/competencias')
      .then(setCompetencias)
      .catch((e) => setErrores(mensajesDeError(e)));
  }, []);

  function cambiar(indice: number, campo: keyof Requerida, valor: string) {
    setRequeridas((previas) => previas.map((r, i) => (i === indice ? { ...r, [campo]: valor } : r)));
  }

  async function aceptar() {
    setErrores([]);
    setGuardando(true);
    try {
      await api.post('/puestos', {
        codigo,
        nombre,
        descripcion,
        empresa,
        competencias: requeridas.map((r) => ({
          codigoCompetencia: r.codigo,
          nombreCompetencia: competencias.find((c) => c.codigo === r.codigo)?.nombre ?? '',
          ponderacionMinima: aNumero(r.ponderacion),
        })),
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
    setEmpresa('');
    setRequeridas([{ codigo: '', ponderacion: '' }]);
    setErrores([]);
    setModal(null);
  }

  function cancelar() {
    if (codigo || nombre || descripcion || empresa) {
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
        migas={[{ texto: 'Inicio', ruta: '/inicio' }, { texto: 'Dar de Alta Puesto' }]}
        usuario={usuario}
        inicialesUsuario={iniciales(usuario)}
      />
      <div className="content">
        <div className="two-col">
          <section className="panel grow">
            <div className="panel-head">Datos del Puesto</div>
            <div className="panel-body tight">
              <div className="form-row">
                <CampoTexto etiqueta="Código" obligatorio maxLargo={LARGO_CODIGO} valor={codigo} onChange={setCodigo} />
                <CampoTexto etiqueta="Empresa" obligatorio maxLargo={LARGO_EMPRESA} valor={empresa} onChange={setEmpresa} />
              </div>
              <div className="form-row">
                <CampoTexto
                  etiqueta="Nombre del Puesto"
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
                titulo="No se pudo dar de alta el puesto:"
                onCerrar={() => setErrores([])}
              />
            </div>
          </section>

          <section className="panel grow">
            <div className="panel-head">Características del Puesto</div>
            <div className="panel-body tight">
              <div className="tbl-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Competencia</th>
                      <th style={{ width: '150px' }}>
                        Ponderación deseada <span className="req-mark">*</span>
                      </th>
                      <th style={{ width: '60px' }} />
                    </tr>
                  </thead>
                  <tbody>
                    {requeridas.map((r, i) => (
                      <tr key={i}>
                        <td>
                          <select
                            className={`opt-input${r.codigo ? ' filled' : ''}`}
                            value={r.codigo}
                            onChange={(e) => cambiar(i, 'codigo', e.target.value)}
                          >
                            <option value="">— Seleccione competencia —</option>
                            {competencias.map((c) => (
                              <option key={c.codigo} value={c.codigo}>
                                {c.nombre}
                              </option>
                            ))}
                          </select>
                        </td>
                        <td>
                          <input
                            className={`opt-input${r.ponderacion ? ' filled' : ''}`}
                            placeholder="0 a 10"
                            value={r.ponderacion}
                            onChange={(e) => cambiar(i, 'ponderacion', e.target.value)}
                          />
                        </td>
                        <td style={{ textAlign: 'center' }}>
                          <Boton
                            tipo="danger"
                            chico
                            titulo="Quitar esta competencia"
                            onClick={() => setRequeridas((previas) => previas.filter((_, j) => j !== i))}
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
                  onClick={() => setRequeridas((previas) => [...previas, { codigo: '', ponderacion: '' }])}
                >
                  + Agregar competencia
                </Boton>
              </div>
              <Mensaje tipo="info" estilo={{ marginTop: 12 }}>
                Cada puesto necesita al menos una competencia, sin repetir, con una ponderación entre 0 y 10.
              </Mensaje>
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

      {modal === 'guardado' && (
        <Modal
          titulo="¡Puesto creado correctamente!"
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
          El puesto <strong>«{guardado}»</strong> se ha creado correctamente.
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
