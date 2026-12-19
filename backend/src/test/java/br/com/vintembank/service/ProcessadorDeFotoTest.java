package br.com.vintembank.service;

import static br.com.vintembank.ImagensDeTeste.abrir;
import static br.com.vintembank.ImagensDeTeste.gravar;
import static br.com.vintembank.ImagensDeTeste.jpegComLocalizacao;
import static br.com.vintembank.ImagensDeTeste.lisa;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import br.com.vintembank.ImagensDeTeste;
import br.com.vintembank.exception.RequisicaoInvalidaException;

class ProcessadorDeFotoTest {

	private static final String IMAGEM_INVALIDA = "O arquivo não é uma imagem JPEG ou PNG válida.";

	private final ProcessadorDeFoto processador = new ProcessadorDeFoto();

	@Test
	void devolveSempreUmJpegDe256() throws Exception {
		for (String formato : new String[] { "jpg", "png" }) {
			byte[] foto = processador.processar(lisa(formato, 800, 300, Color.GREEN));

			assertThat(foto).startsWith(0xFF, 0xD8, 0xFF); // assinatura de um JPEG
			assertThat(abrir(foto).getWidth()).isEqualTo(256);
			assertThat(abrir(foto).getHeight()).isEqualTo(256);
		}
	}

	@Test
	void recortaOCentroSemDeformar() throws Exception {
		// Laterais vermelhas e um quadrado azul no meio: só o azul pode sobrar.
		BufferedImage larga = new BufferedImage(600, 200, BufferedImage.TYPE_INT_RGB);
		Graphics2D desenho = larga.createGraphics();
		desenho.setColor(Color.RED);
		desenho.fillRect(0, 0, 600, 200);
		desenho.setColor(Color.BLUE);
		desenho.fillRect(200, 0, 200, 200);
		desenho.dispose();

		BufferedImage foto = abrir(processador.processar(gravar(larga, "png")));

		for (int x : new int[] { 5, 128, 250 }) {
			Color cor = new Color(foto.getRGB(x, 128));
			assertThat(cor.getBlue()).isGreaterThan(200);
			assertThat(cor.getRed()).isLessThan(60);
		}
	}

	@Test
	void transparenciaViraBrancoENaoPreto() throws Exception {
		byte[] transparente = gravar(new BufferedImage(50, 50, BufferedImage.TYPE_INT_ARGB), "png");

		Color cor = new Color(abrir(processador.processar(transparente)).getRGB(128, 128));

		assertThat(cor.getRed()).isGreaterThan(250);
	}

	@Test
	void apagaALocalizacaoEscondidaNaFoto() throws Exception {
		byte[] original = jpegComLocalizacao();
		assertThat(comoTexto(original)).contains(ImagensDeTeste.LOCALIZACAO_ESCONDIDA);

		byte[] foto = processador.processar(original);

		assertThat(comoTexto(foto)).doesNotContain("GPS").doesNotContain("Exif");
	}

	@Test
	void descartaCodigoEscondidoDepoisDaImagem() throws Exception {
		byte[] script = "<script>alert(1)</script>".getBytes(StandardCharsets.ISO_8859_1);
		byte[] imagem = lisa("png", 50, 50, Color.BLUE);
		byte[] misturado = Arrays.copyOf(imagem, imagem.length + script.length);
		System.arraycopy(script, 0, misturado, imagem.length, script.length);

		assertThat(comoTexto(processador.processar(misturado))).doesNotContain("script");
	}

	@Test
	void recusaBombaDeDescompressaoSemAbrir() throws Exception {
		byte[] bomba = ImagensDeTeste.bombaDeDescompressao();
		assertThat(bomba).hasSizeLessThan(1000);

		assertThatThrownBy(() -> processador.processar(bomba))
				.isInstanceOf(RequisicaoInvalidaException.class)
				.hasMessage("A imagem pode ter no máximo 2048 × 2048 pixels.");
	}

	@Test
	void recusaOQueNaoEJpegNemPng() throws Exception {
		byte[] texto = "<html>não sou uma foto</html>".getBytes(StandardCharsets.UTF_8);
		byte[] svg = "<svg xmlns='http://www.w3.org/2000/svg' onload='alert(1)'/>".getBytes(StandardCharsets.UTF_8);
		byte[] gif = lisa("gif", 50, 50, Color.BLUE);
		byte[] cortado = Arrays.copyOf(lisa("png", 50, 50, Color.BLUE), 40);

		for (byte[] arquivo : new byte[][] { texto, svg, gif, cortado, new byte[0] }) {
			assertThatThrownBy(() -> processador.processar(arquivo))
					.isInstanceOf(RequisicaoInvalidaException.class)
					.hasMessage(IMAGEM_INVALIDA);
		}
	}

	private static String comoTexto(byte[] arquivo) {
		return new String(arquivo, StandardCharsets.ISO_8859_1);
	}

}
