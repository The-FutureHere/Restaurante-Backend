package com.brasa.restaurant.controller;

import com.brasa.restaurant.dto.ImagemProdutoDtos;
import com.brasa.restaurant.security.SecurityUtils;
import com.brasa.restaurant.service.ProductImageService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/produtos")
public class ProductImageController {

    private final ProductImageService service;

    public ProductImageController(ProductImageService service) {
        this.service = service;
    }

    @PostMapping(value = "/imagem", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImagemProdutoDtos.Response enviar(
            @RequestParam("arquivo") MultipartFile arquivo
    ) throws IOException {
        String restauranteId = SecurityUtils.current().restaurantId();

        String url = service.enviar(restauranteId, arquivo.getBytes());

        return new ImagemProdutoDtos.Response(url);
    }
}