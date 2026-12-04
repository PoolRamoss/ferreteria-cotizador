package com.ferrecotiza.quotation;

import com.ferrecotiza.pdf.QuotationPdfRenderer;
import com.ferrecotiza.quotation.QuotationDtos.QuotationDetail;
import com.ferrecotiza.quotation.QuotationDtos.QuotationRequest;
import com.ferrecotiza.quotation.QuotationDtos.QuotationSummary;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/quotations")
@Tag(name = "Cotizaciones")
public class QuotationController {

    private final QuotationService service;
    private final QuotationPdfRenderer pdf;

    public QuotationController(QuotationService service, QuotationPdfRenderer pdf) {
        this.service = service;
        this.pdf = pdf;
    }

    @GetMapping
    @Operation(summary = "Lista cotizaciones, filtrable por estado y por número o cliente")
    public Page<QuotationSummary> list(@RequestParam(required = false) QuotationStatus status,
                                       @RequestParam(required = false) String q,
                                       @PageableDefault(size = 20, sort = {"createdAt", "id"},
                                               direction = Sort.Direction.DESC) Pageable pageable) {
        return service.list(status, q, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una cotización con sus líneas y totales")
    public QuotationDetail get(@PathVariable Long id) {
        return service.get(id);
    }

    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @Operation(summary = "Descarga la cotización en PDF")
    public ResponseEntity<byte[]> pdf(@PathVariable Long id) {
        QuotationDetail detail = service.get(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(detail.number() + ".pdf").build().toString())
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf.render(detail));
    }

    @PostMapping
    @Operation(summary = "Crea una cotización en borrador (los totales se calculan en el servidor)")
    public ResponseEntity<QuotationDetail> create(@Valid @RequestBody QuotationRequest request) {
        QuotationDetail created = service.create(request);
        return ResponseEntity.created(URI.create("/api/quotations/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Edita una cotización (solo en borrador)")
    public QuotationDetail update(@PathVariable Long id, @Valid @RequestBody QuotationRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Elimina una cotización (solo en borrador)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/send")
    @Operation(summary = "Marca la cotización como enviada")
    public QuotationDetail send(@PathVariable Long id) {
        return service.send(id);
    }

    @PostMapping("/{id}/accept")
    @Operation(summary = "Acepta la cotización y descuenta el stock automáticamente")
    public QuotationDetail accept(@PathVariable Long id, Authentication authentication) {
        return service.accept(id, authentication.getName());
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Rechaza la cotización")
    public QuotationDetail reject(@PathVariable Long id) {
        return service.reject(id);
    }
}
