'use client';

import { useState } from 'react';
import { useRouter } from 'next/navigation';

import Boton from '@/components/Boton';
import { CampoTexto } from '@/components/Campo';
import Encabezado from '@/components/Encabezado';
import Grilla from '@/components/Grilla';
import { ListaErrores } from '@/components/Mensaje';
import Panel from '@/components/Panel';
import { useConsultor } from '@/components/SesionConsultor';
import { api, mensajesDeError } from '@/lib/api';
import { iniciales } from '@/lib/sesion';

type OpcionRespuestaDTO = { idPlantilla: number; nombre: string; descripcion: string };

/** CU024: buscar opciones de respuesta por nombre (criterio "contiene"). */
export default function PantallaGestionOpciones() {
  const router = useRouter();
  const usuario = useConsultor();

  const [nombre, setNombre] = useState('');
  const [resultados, setResultados] = useState<OpcionRespuestaDTO[]>([]);
  const [seleccionada, setSeleccionada] = useState<number | null>(null);
  const [buscado, setBuscado] = useState(false);
  const [errores, setErrores] = useState<string[]>([]);

  /** Sin nombre, el sistema devuelve todas las opciones existentes. */
  async function buscar() {
    setErrores([]);
    try {
      const parametros = nombre.trim() ? `?nombre=${encodeURIComponent(nombre.trim())}` : '';
      const datos = await api.get<OpcionRespuestaDTO[]>(`/plantillas${parametros}`);
      setResultados(datos);
      setSeleccionada(null);
      setBuscado(true);
    } catch (e) {
      setErrores(mensajesDeError(e));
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
          { texto: 'Opciones de Respuestas' },
          { texto: 'Gestionar Opciones' },
        ]}
        usuario={usuario}
        inicialesUsuario={iniciales(usuario)}
      />
      <div className="content">
        <Panel titulo="Búsqueda de Opciones de Respuesta">
          <div className="form-row">
            <CampoTexto
              etiqueta="Nombre de la opción de respuesta"
              ancho="wide"
              valor={nombre}
              onChange={(v) => setNombre(v.toUpperCase())}
              onEnter={buscar}
            />
          </div>
          <div className="btn-row">
            <Boton tipo="primary" onClick={buscar}>
              🔍 Buscar
            </Boton>
            <Boton onClick={() => router.push('/inicio')} estilo={{ marginLeft: 'auto' }}>
              ✕ Salir
            </Boton>
          </div>
          <ListaErrores errores={errores} onCerrar={() => setErrores([])} />
        </Panel>

        <section className="panel grow">
          <div className="panel-head">
            Resultados
            {buscado && (
              <span style={{ fontWeight: 'normal', textTransform: 'none', color: '#555' }}>
                {' '}
                — {resultados.length} opción(es) encontrada(s)
              </span>
            )}
          </div>
          <Grilla
            columnas={[{ titulo: 'Nombre', ancho: '300px' }, { titulo: 'Descripción' }]}
            filas={resultados.length}
            buscado={buscado}
            textoVacio="Ejecute una búsqueda para ver resultados"
            textoSinResultados="No se encontraron opciones de respuesta que coincidan con la búsqueda"
          >
            {resultados.map((o) => (
              <tr
                key={o.idPlantilla}
                className={`clk${seleccionada === o.idPlantilla ? ' selected' : ''}`}
                onClick={() => setSeleccionada(seleccionada === o.idPlantilla ? null : o.idPlantilla)}
              >
                <td>{o.nombre}</td>
                <td>{o.descripcion}</td>
              </tr>
            ))}
          </Grilla>
          <div className="action-bar">
            <Boton tipo="primary" onClick={() => router.push('/opciones/nueva')}>
              + Nuevo
            </Boton>
            <Boton tipo="primary" deshabilitado titulo="CU030: no entra en esta entrega">
              ✎ Modificar
            </Boton>
            <Boton tipo="danger" deshabilitado titulo="CU031: no entra en esta entrega">
              ✕ Eliminar
            </Boton>
          </div>
        </section>
      </div>
    </div>
  );
}
