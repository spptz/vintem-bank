package br.com.vintembank.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Iterator;
import java.util.Set;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;

import org.springframework.stereotype.Component;

import br.com.vintembank.exception.RequisicaoInvalidaException;

/**
 * Transforma o arquivo recebido numa foto em que podemos confiar: um JPEG de 256×256 gerado por nós.
 *
 * O nome do arquivo e o Content-Type são escolhidos por quem envia, então não provam nada. O que prova
 * é conseguir abrir a imagem. E nunca guardamos os bytes recebidos: desenhamos a imagem de novo.
 * Com isso, o que vier escondido no arquivo fica para trás, seja um script ou a localização (GPS)
 * que o celular grava nas fotos.
 */
@Component
public class ProcessadorDeFoto {

	static final int LADO = 256;

	/**
	 * Um PNG de poucos KB pode se declarar com 50.000 × 50.000 pixels e, aberto, ocupar gigabytes de memória
	 * (uma "bomba de descompressão"). Por isso as dimensões são conferidas antes de abrir a imagem.
	 */
	private static final int LADO_MAXIMO_RECEBIDO = 2048;

	private static final Set<String> FORMATOS = Set.of("jpeg", "png");
	private static final float QUALIDADE = 0.85f;

	/** @return o JPEG pronto para guardar; lança RequisicaoInvalidaException se não for uma imagem aceita */
	public byte[] processar(byte[] arquivo) {
		return gerarJpeg(quadradaEPequena(abrir(arquivo)));
	}

	private static BufferedImage abrir(byte[] arquivo) {
		// MemoryCache: sem isto, o ImageIO criaria um arquivo temporário no disco a cada foto.
		try (ImageInputStream entrada = new MemoryCacheImageInputStream(new ByteArrayInputStream(arquivo))) {
			Iterator<ImageReader> leitores = ImageIO.getImageReaders(entrada);
			if (!leitores.hasNext()) {
				throw imagemInvalida();
			}
			ImageReader leitor = leitores.next();
			try {
				if (!FORMATOS.contains(leitor.getFormatName().toLowerCase())) {
					throw imagemInvalida();
				}
				// ignoreMetadata = true: nem chegamos a ler os dados escondidos.
				leitor.setInput(entrada, true, true);
				// getWidth e getHeight leem só o cabeçalho do arquivo.
				if (leitor.getWidth(0) > LADO_MAXIMO_RECEBIDO || leitor.getHeight(0) > LADO_MAXIMO_RECEBIDO) {
					throw new RequisicaoInvalidaException("A imagem pode ter no máximo %d × %d pixels."
							.formatted(LADO_MAXIMO_RECEBIDO, LADO_MAXIMO_RECEBIDO));
				}
				return leitor.read(0);
			} finally {
				leitor.dispose();
			}
		} catch (RequisicaoInvalidaException e) {
			throw e;
		} catch (IOException | RuntimeException e) {
			// Num arquivo corrompido, os leitores do Java lançam exceções variadas, não só IOException.
			throw imagemInvalida();
		}
	}

	/** Recorta o quadrado do centro e o redesenha em 256×256, sobre branco (o JPEG não tem transparência). */
	private static BufferedImage quadradaEPequena(BufferedImage original) {
		int lado = Math.min(original.getWidth(), original.getHeight());
		int x = (original.getWidth() - lado) / 2;
		int y = (original.getHeight() - lado) / 2;

		BufferedImage foto = new BufferedImage(LADO, LADO, BufferedImage.TYPE_INT_RGB);
		Graphics2D desenho = foto.createGraphics();
		try {
			desenho.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			desenho.drawImage(original, 0, 0, LADO, LADO, x, y, x + lado, y + lado, Color.WHITE, null);
		} finally {
			desenho.dispose();
		}
		return foto;
	}

	private static byte[] gerarJpeg(BufferedImage foto) {
		ImageWriter escritor = ImageIO.getImageWritersByFormatName("jpeg").next();
		ByteArrayOutputStream saida = new ByteArrayOutputStream();
		try (MemoryCacheImageOutputStream fluxo = new MemoryCacheImageOutputStream(saida)) {
			ImageWriteParam opcoes = escritor.getDefaultWriteParam();
			opcoes.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
			opcoes.setCompressionQuality(QUALIDADE);
			escritor.setOutput(fluxo);
			escritor.write(null, new IIOImage(foto, null, null), opcoes);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		} finally {
			escritor.dispose();
		}
		return saida.toByteArray();
	}

	private static RequisicaoInvalidaException imagemInvalida() {
		return new RequisicaoInvalidaException("O arquivo não é uma imagem JPEG ou PNG válida.");
	}

}
