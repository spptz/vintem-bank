package br.com.vintembank.controller;

import java.io.IOException;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import br.com.vintembank.dto.AlterarPerfilRequest;
import br.com.vintembank.dto.EnderecoRequest;
import br.com.vintembank.dto.FotoResponse;
import br.com.vintembank.dto.MeusDadosResponse;
import br.com.vintembank.dto.PerfilResponse;
import br.com.vintembank.dto.TelefoneRequest;
import br.com.vintembank.exception.RequisicaoInvalidaException;
import br.com.vintembank.service.PerfilService;
import br.com.vintembank.service.ProcessadorDeFoto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Nenhuma rota recebe id de usuário: os dados são sempre os de quem está logado. */
@RestController
@RequestMapping("/perfil")
@Tag(name = "Perfil", description = "Dados cadastrais do usuário logado")
public class PerfilController {

	private final PerfilService perfilService;
	private final ProcessadorDeFoto processadorDeFoto;

	public PerfilController(PerfilService perfilService, ProcessadorDeFoto processadorDeFoto) {
		this.perfilService = perfilService;
		this.processadorDeFoto = processadorDeFoto;
	}

	@GetMapping
	@Operation(summary = "Nome, CPF mascarado, e-mail, telefone, endereço, agência e conta")
	public PerfilResponse consultar(@UsuarioLogado Long usuarioId) {
		return perfilService.consultar(usuarioId);
	}

	@PatchMapping
	@Operation(summary = "Altera o nome e/ou o e-mail",
			description = "Envie só o que quer mudar. Trocar o e-mail exige a senhaAtual (422 se estiver errada). "
					+ "409 se o e-mail já for de outra conta.")
	public PerfilResponse alterar(@UsuarioLogado Long usuarioId, @Valid @RequestBody AlterarPerfilRequest pedido) {
		return perfilService.alterar(usuarioId, pedido);
	}

	@PutMapping("/telefone")
	@Operation(summary = "Adiciona ou altera o telefone")
	public PerfilResponse salvarTelefone(@UsuarioLogado Long usuarioId, @Valid @RequestBody TelefoneRequest pedido) {
		return perfilService.salvarTelefone(usuarioId, pedido.telefone());
	}

	@DeleteMapping("/telefone")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Exclui o telefone")
	public void excluirTelefone(@UsuarioLogado Long usuarioId) {
		perfilService.excluirTelefone(usuarioId);
	}

	@PutMapping("/endereco")
	@Operation(summary = "Adiciona ou substitui o endereço")
	public PerfilResponse salvarEndereco(@UsuarioLogado Long usuarioId, @Valid @RequestBody EnderecoRequest pedido) {
		return perfilService.salvarEndereco(usuarioId, pedido);
	}

	@DeleteMapping("/endereco")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Exclui o endereço")
	public void excluirEndereco(@UsuarioLogado Long usuarioId) {
		perfilService.excluirEndereco(usuarioId);
	}

	@PutMapping(path = "/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@Operation(summary = "Adiciona ou troca a foto de perfil",
			description = "JPEG ou PNG de até 2 MB e 2048 × 2048 pixels. A API recorta o centro, reduz para "
					+ "256 × 256 e descarta os dados escondidos no arquivo, como a localização.")
	public FotoResponse salvarFoto(@UsuarioLogado Long usuarioId,
			@RequestPart(name = "foto", required = false) MultipartFile arquivo) throws IOException {
		if (arquivo == null || arquivo.isEmpty()) {
			throw new RequisicaoInvalidaException("Envie a imagem no campo \"foto\".");
		}
		// Processar fica fora da transação, para não segurar uma conexão do banco durante esse trabalho.
		return perfilService.salvarFoto(usuarioId, processadorDeFoto.processar(arquivo.getBytes()));
	}

	@GetMapping(path = "/foto", produces = MediaType.IMAGE_JPEG_VALUE)
	@Operation(summary = "A foto de perfil do usuário logado; 404 se não houver")
	public byte[] foto(@UsuarioLogado Long usuarioId) {
		return perfilService.foto(usuarioId);
	}

	@DeleteMapping("/foto")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Exclui a foto de perfil")
	public void excluirFoto(@UsuarioLogado Long usuarioId) {
		perfilService.excluirFoto(usuarioId);
	}

	@GetMapping("/meus-dados")
	@Operation(summary = "Baixa o cadastro e o histórico completo em JSON (LGPD)")
	public ResponseEntity<MeusDadosResponse> meusDados(@UsuarioLogado Long usuarioId) {
		// "attachment" diz ao navegador para salvar como arquivo em vez de abrir na tela.
		String comoArquivo = ContentDisposition.attachment().filename("vintem-meus-dados.json").build().toString();
		return ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_DISPOSITION, comoArquivo)
				.body(perfilService.meusDados(usuarioId));
	}

}
