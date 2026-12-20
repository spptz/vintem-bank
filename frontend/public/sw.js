// Service worker: um pedacinho do site que o navegador mantém vivo mesmo com a aba fechada.
// Aqui ele só faz uma coisa: mostrar os avisos que chegam por push e abrir o site quando alguém toca neles.

self.addEventListener('install', () => self.skipWaiting())
// Passa a cuidar das abas que já estavam abertas, sem esperar um recarregamento.
self.addEventListener('activate', (evento) => evento.waitUntil(self.clients.claim()))

self.addEventListener('push', (evento) => {
  let aviso
  try {
    aviso = evento.data.json()
  } catch {
    aviso = { titulo: 'Vintém Bank', corpo: 'Você tem uma notificação nova.', url: '/notificacoes' }
  }
  evento.waitUntil(
    (async () => {
      await self.registration.showNotification(aviso.titulo, {
        body: aviso.corpo,
        icon: '/icone-192.png',
        tag: aviso.tag,
        data: { url: aviso.url },
      })
      // As abas abertas atualizam o número do sininho na hora, sem esperar a próxima checagem.
      for (const aba of await self.clients.matchAll({ type: 'window' })) aba.postMessage('aviso-novo')
    })(),
  )
})

self.addEventListener('notificationclick', (evento) => {
  evento.notification.close()
  // Só caminhos do próprio site: um endereço de fora vira a página inicial.
  const pedido = new URL(evento.notification.data?.url ?? '/', self.location.origin)
  const destino = pedido.origin === self.location.origin ? pedido.href : self.location.origin + '/'
  evento.waitUntil(
    (async () => {
      const abas = await self.clients.matchAll({ type: 'window', includeUncontrolled: true })
      const aberta = abas.find((aba) => new URL(aba.url).origin === self.location.origin)
      if (aberta) {
        await aberta.focus()
        try {
          return await aberta.navigate(destino)
        } catch {
          // Uma aba que este service worker ainda não controla não aceita navigate(): abre outra.
        }
      }
      return self.clients.openWindow(destino)
    })(),
  )
})
