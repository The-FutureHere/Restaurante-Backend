package com.brasa.restaurant.service;

import com.brasa.restaurant.exception.ApiExceptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;

@Service
public class ProductImageService {

    private static final Logger LOG = LoggerFactory.getLogger(ProductImageService.class);

    public static final int TAMANHO_MAXIMO_BYTES = 1024 * 1024;

    private final String supabaseUrl;
    private final String bucket;
    private final String chave;
    private final HttpClient http;

    public ProductImageService(
            @Value("${app.storage.supabase-url}") String supabaseUrl,
            @Value("${app.storage.bucket}") String bucket,
            @Value("${app.storage.secret-key}") String chave
    ) {
        this.supabaseUrl = removerBarraFinal(supabaseUrl);
        this.bucket = bucket == null ? "" : bucket.trim();
        this.chave = chave == null ? "" : chave.trim();
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    /**
     * Valida a imagem, envia para o bucket do Supabase e devolve a URL publica.
     * Cada restaurante grava na propria pasta: {restauranteId}/{uuid}.{ext}
     */
    public String enviar(String restauranteId, byte[] conteudo) {
        if (!configurado()) {
            throw new ApiExceptions.Business("O envio de imagens ainda não está configurado.");
        }

        if (conteudo == null || conteudo.length == 0) {
            throw new ApiExceptions.Business("Nenhuma imagem foi enviada.");
        }

        if (conteudo.length > TAMANHO_MAXIMO_BYTES) {
            throw new ApiExceptions.Business("A imagem deve ter no máximo 1 MB.");
        }

        TipoImagem tipo = TipoImagem.detectar(conteudo);

        if (tipo == null) {
            throw new ApiExceptions.Business("Formato inválido. Envie uma imagem JPG, PNG ou WebP.");
        }

        String caminho = restauranteId + "/" + UUID.randomUUID() + "." + tipo.extensao();

        HttpRequest.Builder requisicao = HttpRequest.newBuilder()
                .uri(URI.create(supabaseUrl + "/storage/v1/object/" + bucket + "/" + caminho))
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", tipo.contentType())
                .header("apikey", chave)
                .POST(HttpRequest.BodyPublishers.ofByteArray(conteudo));

        // As chaves novas (sb_secret_...) nao sao JWT e vao so no cabecalho apikey.
        // A chave antiga (service_role) e um JWT e tambem vai em Authorization.
        if (chave.startsWith("eyJ")) {
            requisicao.header("Authorization", "Bearer " + chave);
        }

        try {
            HttpResponse<String> resposta =
                    http.send(requisicao.build(), HttpResponse.BodyHandlers.ofString());

            int status = resposta.statusCode();

            if (status < 200 || status >= 300) {
                LOG.warn("Falha no upload ao Storage: status={} corpo={}", status, resumir(resposta.body()));

                throw new ApiExceptions.Business(
                        "Não foi possível enviar a imagem (código " + status + ")."
                );
            }
        } catch (IOException erro) {
            LOG.warn("Erro de conexao com o Storage: {}", erro.getMessage());

            throw new ApiExceptions.Business("Não foi possível conectar ao armazenamento de imagens.");
        } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();

            throw new ApiExceptions.Business("O envio da imagem foi interrompido. Tente novamente.");
        }

        return supabaseUrl + "/storage/v1/object/public/" + bucket + "/" + caminho;
    }

    private boolean configurado() {
        return !supabaseUrl.isEmpty()
                && !bucket.isEmpty()
                && !chave.isEmpty()
                && !chave.startsWith("COLE_");
    }

    private static String removerBarraFinal(String valor) {
        String texto = valor == null ? "" : valor.trim();

        while (texto.endsWith("/")) {
            texto = texto.substring(0, texto.length() - 1);
        }

        return texto;
    }

    private static String resumir(String texto) {
        if (texto == null) {
            return "";
        }

        return texto.length() > 300 ? texto.substring(0, 300) : texto;
    }
}