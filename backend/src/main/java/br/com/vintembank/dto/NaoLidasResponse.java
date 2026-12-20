package br.com.vintembank.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record NaoLidasResponse(@Schema(example = "2") long quantidade) {
}
