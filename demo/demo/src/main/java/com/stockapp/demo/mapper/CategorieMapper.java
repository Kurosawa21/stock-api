package com.stockapp.demo.mapper;

import com.stockapp.demo.dto.request.CategorieRequest;
import com.stockapp.demo.dto.response.MappedCategorieDetailResponse;
import com.stockapp.demo.dto.response.MappedCategorieResponse;
import com.stockapp.demo.model.Categorie;
import com.stockapp.demo.model.Produit;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import java.util.List;

/**
 * Convertit les catégories entre l'entité JPA et les objets échangés avec le client (DTO).
 *
 * <p>BUT : ne jamais exposer l'entité directement par l'API (pas de fuite de champs internes, pas de
 * problèmes de chargement paresseux). MapStruct génère l'implémentation à la compilation
 * ({@code CategorieMapperImpl}) ; {@code componentModel = "spring"} en fait un bean injectable.</p>
 *
 * <p>{@code unmappedTargetPolicy = ERROR} : la compilation échoue si un champ de destination n'est pas
 * rempli, ce qui évite d'oublier un champ lors d'une évolution.</p>
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface CategorieMapper {

    /**
     * Entité vers réponse courte (liste des catégories).
     *
     * @param categorie entité lue en base
     * @return DTO de réponse sans la liste des produits
     */
    MappedCategorieResponse toResponse(Categorie categorie);

    /**
     * Entité vers réponse détaillée (inclut les SKU des produits, voir {@link #skus(List)}).
     *
     * @param categorie entité lue en base
     * @return DTO de réponse détaillé
     */
    MappedCategorieDetailResponse toDetail(Categorie categorie);

    /**
     * Requête de création vers nouvelle entité. L'identifiant est attribué par la base et la liste des
     * produits se remplit par la relation : on les ignore ici.
     *
     * @param request données envoyées par le client
     * @return entité prête à être enregistrée
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "produits", ignore = true)
    Categorie toEntity(CategorieRequest request);

    /**
     * Applique une requête de modification sur une entité EXISTANTE (mise à jour en place).
     * L'identifiant et les produits ne sont jamais modifiés par cette opération.
     *
     * @param request   nouvelles valeurs envoyées par le client
     * @param categorie entité à modifier
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "produits", ignore = true)
    void updateEntity(CategorieRequest request, @MappingTarget Categorie categorie);

    /**
     * Méthode utilisée automatiquement par MapStruct pour convertir List&lt;Produit&gt; en List&lt;String&gt;
     * dans {@link #toDetail(Categorie)} : on n'expose que les SKU, pas les produits complets.
     *
     * @param produits produits de la catégorie
     * @return la liste de leurs SKU
     */
    default List<String> skus(List<Produit> produits) {
        return produits.stream().map(Produit::getSku).toList();
    }
}
