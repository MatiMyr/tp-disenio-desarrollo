'use client';

import { useRef, useState } from 'react';
import { useRouter } from 'next/navigation';

import Boton from '@/components/Boton';
import Encabezado from '@/components/Encabezado';
import { ListaErrores } from '@/components/Mensaje';
import Modal from '@/components/Modal';
import Panel from '@/components/Panel';
import { useConsultor } from '@/components/SesionConsultor';
import { api, mensajesDeError } from '@/lib/api';
import { iniciales } from '@/lib/sesion';

type EstadisticaImportacionDTO = {
  candidatosCreados: number;
  candidatosActualizados: number;
  candidatosEliminados: number;
};

/** CU006: importar candidatos desde el csv del sistema de candidatos y CV. */
export default function PantallaImportarCandidatos() {
  const router = useRouter();
  const usuario = useConsultor();
  const selector = useRef<HTMLInputElement>(null);

  const [archivo, setArchivo] = useState<File | null>(null);
  const [errores, setErrores] = useState<string[]>([]);
  const [importando, setImportando] = useState(false);
  const [avance, setAvance] = useState(0);
  const [resultado, setResultado] = useState<EstadisticaImportacionDTO | null>(null);

  function elegir(elegido: File | null) {
    setErrores([]);
    if (elegido && !elegido.name.toLowerCase().endsWith('.csv')) {
      setArchivo(null);
      setErrores(['El archivo debe ser un csv (extensión .csv)']);
      return;
    }
    setArchivo(elegido);
  }

  async function importar() {
    if (!archivo) {
      setErrores(['Debe seleccionar el archivo csv a importar']);
      return;
    }
    setErrores([]);
    setAvance(0);
    setImportando(true);
    try {
      setResultado(await api.subir<EstadisticaImportacionDTO>('/candidatos/importacion', archivo, setAvance));
    } catch (e) {
      setErrores(mensajesDeError(e));
    } finally {
      setImportando(false);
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
          { texto: 'Configuración' },
          { texto: 'Importar Candidatos' },
        ]}
        usuario={usuario}
        inicialesUsuario={iniciales(usuario)}
      />
      <div className="content" style={{ gap: 18 }}>
        <div className="home-top">
          <h1>Importar candidatos</h1>
        </div>

        <ListaErrores
          errores={errores}
          titulo={errores.length > 1 ? 'No se pudo importar. Se encontraron los siguientes errores:' : undefined}
          onCerrar={() => setErrores([])}
        />

        <Panel
          titulo="Archivo del sistema de candidatos y CV"
          pie={
            <>
              <Boton onClick={() => router.push('/inicio')} deshabilitado={importando}>
                Cancelar
              </Boton>
              <Boton tipo="primary" onClick={importar} deshabilitado={importando || !archivo}>
                Importar
              </Boton>
            </>
          }
        >
          <p style={{ marginTop: 0 }}>
            Seleccione el archivo csv a importar. Las columnas van separadas por punto y coma y la
            primera fila trae sus nombres: nro candidato, apellido, nombre, nro documento, tipo
            documento, fecha de nacimiento (aaaa-mm-dd), género (H/M), nacionalidad, email,
            escolaridad y eliminado (True/False).
          </p>
          <input
            ref={selector}
            type="file"
            accept=".csv,text/csv"
            style={{ display: 'none' }}
            onChange={(e) => {
              elegir(e.target.files?.[0] ?? null);
              e.target.value = '';
            }}
          />
          <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
            <Boton onClick={() => selector.current?.click()} deshabilitado={importando}>
              Seleccionar archivo…
            </Boton>
            <span>{archivo ? archivo.name : 'Ningún archivo seleccionado'}</span>
          </div>

          {importando && (
            <div style={{ marginTop: 16 }}>
              <div className="progress-wrap">
                <div className="progress-fill" style={{ width: `${avance}%` }} />
              </div>
              <span>{avance < 100 ? `Enviando archivo… ${avance}%` : 'Importando candidatos…'}</span>
            </div>
          )}
        </Panel>
      </div>

      {resultado && (
        <Modal
          titulo="Importación exitosa"
          colorTitulo="var(--success)"
          centrado
          acciones={
            <Boton tipo="primary" onClick={() => router.push('/inicio')}>
              Aceptar
            </Boton>
          }
        >
          <p>Los candidatos se importaron correctamente.</p>
          <p>Candidatos creados: <strong>{resultado.candidatosCreados}</strong></p>
          <p>Candidatos actualizados: <strong>{resultado.candidatosActualizados}</strong></p>
          <p>Candidatos eliminados: <strong>{resultado.candidatosEliminados}</strong></p>
        </Modal>
      )}
    </div>
  );
}
