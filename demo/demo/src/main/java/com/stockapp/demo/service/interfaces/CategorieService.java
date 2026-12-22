
package com.stockapp.demo.service.interfaces;

import com.stockapp.demo.dto.request.CategorieRequest;
import com.stockapp.demo.dto.response.CategorieDetailResponse;
import com.stockapp.demo.dto.response.CategorieResponse;
import com.stockapp.demo.dto.response.MappedCategorieDetailResponse;
import com.stockapp.demo.dto.response.MappedCategorieResponse;
import com.stockapp.demo.model.Categorie;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

/**
 *
 * @author TwAw
 */
public interface CategorieService {

    public MappedCategorieResponse creer(CategorieRequest request);
    public MappedCategorieResponse modifier(Long id, CategorieRequest request);

   // public Categorie upsert(Categorie categorie);

    public MappedCategorieResponse getById(Long id);

    public MappedCategorieResponse getByName(String name);

    //public List<Categorie> getAllCategorie();

    public void deleteById(Long id);

    //public Page<Categorie> getAllPageableCategorie(Pageable pageable);//deprecated

    public Page<MappedCategorieResponse> getAllPageableCategorieMapped(Pageable pageable);

    public Page<MappedCategorieResponse> getAllPageableSpecCategorie(Pageable pageable,
                                                                     String query, BigDecimal prix);

    //List<CategorieDetailResponse> listerAvecProduitsNaif();

    //List<CategorieDetailResponse> listerAvecProduits();

    Page<MappedCategorieDetailResponse> listerAvecProduitsPageable(Pageable pageable);

    //Page<CategorieDetailResponse> listerAvecProduitsPagine(Pageable pageable);
}
