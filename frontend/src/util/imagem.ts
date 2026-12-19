/** Lado da foto enviada, em pixels: o mesmo tamanho em que a API guarda. */
const LADO = 256

/**
 * Corta a imagem em quadrado, pelo centro, reduz e devolve um JPEG pequeno.
 * Assim uma foto de 5 MB do celular vira algumas dezenas de KB antes de sair do aparelho.
 *
 * Lança um erro se o navegador não conseguir abrir o arquivo como imagem.
 */
export async function prepararFoto(arquivo: File): Promise<Blob> {
  const imagem = await createImageBitmap(arquivo) // já respeita a rotação gravada pelo celular
  const lado = Math.min(imagem.width, imagem.height)
  const x = (imagem.width - lado) / 2
  const y = (imagem.height - lado) / 2

  // O <canvas> é uma área de desenho. Este nunca vai para a tela: só serve para redesenhar a foto menor.
  const canvas = document.createElement('canvas')
  canvas.width = LADO
  canvas.height = LADO
  const desenho = canvas.getContext('2d')
  if (!desenho) throw new Error('Canvas indisponível.')
  desenho.fillStyle = '#fff' // JPEG não tem transparência; sem isto, ela viraria preto
  desenho.fillRect(0, 0, LADO, LADO)
  desenho.imageSmoothingQuality = 'high'
  desenho.drawImage(imagem, x, y, lado, lado, 0, 0, LADO, LADO)
  imagem.close()

  return new Promise((resolver, rejeitar) => {
    canvas.toBlob((blob) => (blob ? resolver(blob) : rejeitar(new Error('Não foi possível gerar a foto.'))), 'image/jpeg', 0.9)
  })
}
