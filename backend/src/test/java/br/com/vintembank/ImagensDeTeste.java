package br.com.vintembank;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import javax.imageio.ImageIO;

/** Gera imagens (e arquivos que fingem ser imagens) para os testes de upload. */
public final class ImagensDeTeste {

	public static final String LOCALIZACAO_ESCONDIDA = "GPS -19.9227 -43.9451";

	private ImagensDeTeste() {
	}

	/** Uma imagem lisa, de uma cor só. */
	public static byte[] lisa(String formato, int largura, int altura, Color cor) throws IOException {
		BufferedImage imagem = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
		Graphics2D desenho = imagem.createGraphics();
		desenho.setColor(cor);
		desenho.fillRect(0, 0, largura, altura);
		desenho.dispose();
		return gravar(imagem, formato);
	}

	public static byte[] gravar(BufferedImage imagem, String formato) throws IOException {
		ByteArrayOutputStream saida = new ByteArrayOutputStream();
		if (!ImageIO.write(imagem, formato, saida)) {
			throw new IOException("Formato sem suporte: " + formato);
		}
		return saida.toByteArray();
	}

	public static BufferedImage abrir(byte[] arquivo) throws IOException {
		return ImageIO.read(new ByteArrayInputStream(arquivo));
	}

	/** Um JPEG válido com um bloco de metadados EXIF (APP1), onde os celulares gravam a localização. */
	public static byte[] jpegComLocalizacao() throws IOException {
		byte[] jpeg = lisa("jpg", 100, 100, Color.BLUE);
		byte[] exif = ("Exif\0\0" + LOCALIZACAO_ESCONDIDA).getBytes(StandardCharsets.ISO_8859_1);
		ByteBuffer resultado = ByteBuffer.allocate(jpeg.length + 4 + exif.length);
		resultado.put(jpeg, 0, 2); // FF D8: início do JPEG
		resultado.put((byte) 0xFF).put((byte) 0xE1).putShort((short) (exif.length + 2)).put(exif);
		resultado.put(jpeg, 2, jpeg.length - 2);
		return resultado.array();
	}

	/** Um PNG minúsculo que se declara com 50.000 × 50.000 pixels: aberto, ocuparia gigabytes. */
	public static byte[] bombaDeDescompressao() throws IOException {
		byte[] png = lisa("png", 1, 1, Color.BLACK);
		// No PNG, a largura e a altura ficam sempre nos bytes 16 a 23.
		ByteBuffer.wrap(png).putInt(16, 50_000).putInt(20, 50_000);
		return png;
	}

}
