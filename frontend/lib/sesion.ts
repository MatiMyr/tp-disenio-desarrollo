/**
 * Sesion del navegador. Al ingresar (CU001) el backend devuelve un token: se
 * guarda junto con el nombre del consultor o el numero de cuestionario del
 * candidato, y viaja en el header Authorization: Bearer en cada pedido.
 */

const CLAVE_TOKEN = 'capitalhumano.token';
const CLAVE_CONSULTOR = 'capitalhumano.consultor';
const CLAVE_CUESTIONARIO = 'capitalhumano.idCuestionario';

function leer(clave: string): string | null {
  if (typeof window === 'undefined') {
    return null;
  }
  try {
    return window.sessionStorage.getItem(clave);
  } catch {
    return null;
  }
}

function escribir(clave: string, valor: string | null) {
  if (typeof window === 'undefined') {
    return;
  }
  try {
    if (valor === null) {
      window.sessionStorage.removeItem(clave);
    } else {
      window.sessionStorage.setItem(clave, valor);
    }
  } catch {
    // el navegador puede tener el almacenamiento bloqueado
  }
}

export function tokenActual(): string | null {
  return leer(CLAVE_TOKEN);
}

export function consultorActual(): string | null {
  return leer(CLAVE_CONSULTOR);
}

export function guardarConsultor(nombreUsuario: string, token: string) {
  escribir(CLAVE_CONSULTOR, nombreUsuario);
  escribir(CLAVE_TOKEN, token);
}

export function cuestionarioActual(): number | null {
  const valor = leer(CLAVE_CUESTIONARIO);
  return valor === null ? null : Number(valor);
}

export function guardarCuestionario(idCuestionario: number, token: string) {
  escribir(CLAVE_CUESTIONARIO, String(idCuestionario));
  escribir(CLAVE_TOKEN, token);
}

export function cerrarSesion() {
  const token = tokenActual();
  if (token) {
    // se avisa al servidor para que invalide el token; si falla igual se limpia el navegador
    fetch('/api/auth/cerrar', {
      method: 'POST',
      headers: { Authorization: `Bearer ${token}` },
      keepalive: true,
    }).catch(() => undefined);
  }
  olvidarSesion();
}

/** Borra la sesion del navegador sin avisar al servidor (por ejemplo, si el token ya vencio). */
export function olvidarSesion() {
  escribir(CLAVE_TOKEN, null);
  escribir(CLAVE_CONSULTOR, null);
  escribir(CLAVE_CUESTIONARIO, null);
}

export function iniciales(nombre: string): string {
  const partes = nombre.trim().split(/\s+/);
  if (partes.length === 1) {
    return partes[0].slice(0, 2).toUpperCase();
  }
  return (partes[0][0] + partes[1][0]).toUpperCase();
}
