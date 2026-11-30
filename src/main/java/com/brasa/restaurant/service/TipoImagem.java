package com.brasa.restaurant.service;

public enum TipoImagem {

    JPEG("image/jpeg", "jpg"),
    PNG("image/png", "png"),
    WEBP("image/webp", "webp");

    private final String contentType;
    private final String extensao;

    TipoImagem(String contentType, String extensao) {
        this.contentType = contentType;
        this.extensao = extensao;
    }

    public String contentType() {
        return contentType;
    }

    public String extensao() {
        return extensao;
    }

    /**
     * Descobre o tipo pelos primeiros bytes do arquivo, sem confiar no nome
     * nem no Content-Type informados pelo navegador. Retorna null se nao for
     * JPG, PNG ou WebP.
     */
    public static TipoImagem detectar(byte[] b) {
        if (b == null || b.length < 12) {
            return null;
        }

        boolean jpeg = (b[0] & 0xFF) == 0xFF
                && (b[1] & 0xFF) == 0xD8
                && (b[2] & 0xFF) == 0xFF;

        if (jpeg) {
            return JPEG;
        }

        boolean png = (b[0] & 0xFF) == 0x89
                && b[1] == 'P'
                && b[2] == 'N'
                && b[3] == 'G'
                && b[4] == 0x0D
                && b[5] == 0x0A
                && b[6] == 0x1A
                && b[7] == 0x0A;

        if (png) {
            return PNG;
        }

        boolean webp = b[0] == 'R'
                && b[1] == 'I'
                && b[2] == 'F'
                && b[3] == 'F'
                && b[8] == 'W'
                && b[9] == 'E'
                && b[10] == 'B'
                && b[11] == 'P';

        if (webp) {
            return WEBP;
        }

        return null;
    }
}