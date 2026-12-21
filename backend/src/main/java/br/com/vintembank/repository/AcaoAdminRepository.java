package br.com.vintembank.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.vintembank.dto.AcaoAdminResponse;
import br.com.vintembank.entity.AcaoAdmin;

/** Só inclui e lê: o registro do que os administradores fazem nunca muda. */
public interface AcaoAdminRepository extends RepositorioSomenteInclusao<AcaoAdmin, Long> {

	String SELECAO = """
			select new br.com.vintembank.dto.AcaoAdminResponse(
				a.id, a.tipo, admin.nome, conta.numero, titular.nome, a.transacao.id, a.motivo, a.dataHora)
			from AcaoAdmin a join a.admin admin join a.conta conta join conta.usuario titular""";

	@Query(value = SELECAO + " order by a.dataHora desc, a.id desc",
			countQuery = "select count(a) from AcaoAdmin a")
	Page<AcaoAdminResponse> listar(Pageable pagina);

	/** As que mudaram alguma coisa na conta (as consultas ficam de fora), da mais recente para a mais antiga. */
	@Query(SELECAO + """
			 where conta.id = :contaId and a.motivo is not null
			order by a.dataHora desc, a.id desc""")
	List<AcaoAdminResponse> daConta(@Param("contaId") Long contaId, Pageable quantas);

}
