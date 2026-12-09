package com.stockapp.demo.controller;

import com.stockapp.demo.dto.request.CategorieRequest;
import com.stockapp.demo.dto.response.*;
import com.stockapp.demo.service.interfaces.CategorieService;
import com.stockapp.demo.config.AppProperties;
import com.stockapp.demo.model.Categorie;
import com.stockapp.demo.repository.CategorieSpecifications;
import com.stockapp.demo.exception.ResourceNotFoundException;
import com.stockapp.demo.exception.DuplicateCategorieException;
import com.stockapp.demo.exception.InvalidRequestException;

import com.stockapp.demo.util.TriAutorise;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.data.jpa.domain.Specification;
import org.springdoc.core.annotations.ParameterObject;

@Tag(name = "Categorie", description = "Gestion des categorie de stock")
@RestController
@RequestMapping("/api/categories")
@PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE')")
public class CategorieController {

    //private final Map<Long, Categorie> categories = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    private static final Set<String> TRIS_AUTORISES = Set.of("id", "name", "prix");

    private final CategorieService categorieService;
    private final AppProperties properties;
    public CategorieController(CategorieService categorieService, AppProperties properties) {

        this.categorieService = categorieService;
        this.properties = properties;
    }

    @GetMapping("/avec-produits-pagine")
    public PageResponse<MappedCategorieDetailResponse> listerAvecProduitsPagine(
            @ParameterObject @PageableDefault(size = 10, sort = "name") Pageable pageable) {
        TriAutorise.verifier(pageable, TRIS_AUTORISES);
        //return PageResponse.from(categorieService.listerAvecProduitsPagine(pageable));
        return PageResponse.from(categorieService.listerAvecProduitsPageable(pageable));
    }

    @GetMapping("/avec-produits")
    public List<CategorieDetailResponse> listerAvecProduits(
            @RequestParam(defaultValue = "false") boolean naif) {
        return naif ? categorieService.listerAvecProduitsNaif()
                : categorieService.listerAvecProduits();
    }

    @GetMapping("/all")
    public PageResponse<CategorieResponse> lister( @RequestParam(required = false) String q,
                                                   @RequestParam(required = false) BigDecimal prix,
                                                   @PageableDefault(size = 2, sort = "name") Pageable pageable) {
        TriAutorise.verifier(pageable, TRIS_AUTORISES);

        if (prix != null && prix.intValue() > 1000) {
            throw new InvalidRequestException("prix ne peut pas dépasser 1000");
        }

        // 2. Assemblage des briques : on part d'une condition toujours vraie
        Specification<Categorie> spec = (root, query, cb) -> cb.conjunction();//PROHIBIED : to do in the service
        /*if (categorieId != null) {
            spec = spec.and(CategorieSpecifications.categorieId(categorieId));
        }*/
        if (q != null && !q.isBlank()) {
            spec = spec.and(CategorieSpecifications.nomContient(q.trim()));
        }
        if (prix != null) {
            spec = spec.and(CategorieSpecifications.prix(prix));
        }

        Page<CategorieResponse> page = categorieService.getAllPageableSpecCategorie(spec, pageable);
        //return PageResponse.from(page.map(CategorieResponse::from));
        return PageResponse.from(page);
    }

    @GetMapping
    public ResponseEntity<List<CategorieResponse>> lister() {
        String appname = properties.name();
        System.out.println("getting all categorie from Dev for "+appname);

        List<CategorieResponse> allCategories = categorieService.getAllCategorie().stream()
                .sorted(Comparator.comparing(Categorie::getId))
                .map(CategorieResponse::from)
                .toList();
        return new ResponseEntity<>(
                allCategories,
                HttpStatus.OK
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<CategorieResponse>  lire(@PathVariable Long id) {

        System.out.println("getting categorie "+id);
        //PROHIBIED : to do in the service. NEVER use the entity in the controler.
        //ALWAYS use DTOs
        Categorie categorie = categorieService.getById(id);

        if (categorie == null) {
            //return ResponseEntity.notFound().build();
            throw new ResourceNotFoundException("Categorie", id);
        }

        return ResponseEntity.ok(CategorieResponse.from(categorie));
    }

    @Operation(summary = "Créer une catégorie", description = "La catégorie doit être unique.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Catégorie créé"),
            @ApiResponse(responseCode = "400", description = "Données invalides"),
            @ApiResponse(responseCode = "409", description = "Catégorie déjà enregistrée")
    })
    @PostMapping("/add")
    public ResponseEntity<MappedCategorieResponse> creer(@Valid @RequestBody CategorieRequest request) {
        System.out.println("begining categorie adding.. : "+request);

        //boolean skuExiste = produits.values().stream()
        //        .anyMatch(p -> p.sku().equals(request.sku()));
//        Categorie categorie = categorieService.getByName(request.name());
//        if (categorie != null && categorie.getId() != 0) {
//            throw new DuplicateCategorieException(request.name());
//        }

        //long id = sequence.incrementAndGet();
        //categorie = categorieService.upsert(new Categorie(request.name(), request.prix()));
        MappedCategorieResponse categorieDetailResponse = categorieService.creer(request);
        //categories.put(id, categorie);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(categorieDetailResponse.id()).toUri();
        return ResponseEntity.created(location).body(categorieDetailResponse);
        //return new ResponseEntity<>(categorie, HttpStatus.CREATED);

    }

    @PutMapping("/update/{id}")
    public ResponseEntity<CategorieResponse> modifier(@PathVariable Long id, @Valid @RequestBody CategorieRequest request) {
        System.out.println("getting categorie "+id);
        Categorie categorie = categorieService.getById(id);
        if (categorie == null) {
            //return ResponseEntity.notFound().build();
            throw new ResourceNotFoundException("Categorie", id);
        }
        categorie.setName(request.name());
        categorie = categorieService.upsert(categorie);
        return ResponseEntity.ok(CategorieResponse.from(categorie));
    }

    //@ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/delete/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> supprimer(@PathVariable Long id) {
        // This returns a JSON or XML with the users
        categorieService.deleteById(id);
        System.out.println("deleted categorie "+id);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /*private Categorie trouver(Long id) {
        Categorie categorie = categories.get(id);
        if (categorie == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Catégorie introuvable : " + id);
        }
        return categorie;
    }*/
}