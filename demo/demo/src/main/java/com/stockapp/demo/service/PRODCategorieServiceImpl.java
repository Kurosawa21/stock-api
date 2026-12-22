/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.stockapp.demo.service;

import com.stockapp.demo.dto.request.CategorieRequest;
import com.stockapp.demo.dto.response.CategorieDetailResponse;
import com.stockapp.demo.dto.response.CategorieResponse;
import com.stockapp.demo.dto.response.MappedCategorieDetailResponse;
import com.stockapp.demo.dto.response.MappedCategorieResponse;
import com.stockapp.demo.model.*;
import com.stockapp.demo.repository.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import com.stockapp.demo.service.interfaces.CategorieService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import org.springframework.transaction.annotation.Transactional;


/**
 *
 * @author TwAw
 */
@Service
@Profile("prod")
public class PRODCategorieServiceImpl implements CategorieService {

    //@Autowired //not recommanded
    //private CategorieRepository categorieRepository;

    //recommanded
    private final CategorieRepository categorieRepository;
    public PRODCategorieServiceImpl(CategorieRepository categorieRepository) {
        this.categorieRepository = categorieRepository;
    }


    @Override
    public MappedCategorieResponse creer(CategorieRequest request) {
        return null;
    }

    @Override
    public MappedCategorieResponse modifier(Long id, CategorieRequest request) {
        return null;
    }

    @Override
    public MappedCategorieResponse getById(Long id) {
        return null;
    }

    @Override
    public MappedCategorieResponse getByName(String name) {
        return null;
    }

    @Override
    public void deleteById(Long id) {

    }

    @Override
    public Page<MappedCategorieResponse> getAllPageableCategorieMapped(Pageable pageable) {
        return null;
    }

    @Override
    public Page<MappedCategorieResponse> getAllPageableSpecCategorie(Pageable pageable, String query, BigDecimal prix) {
        return null;
    }

    @Override
    public Page<MappedCategorieDetailResponse> listerAvecProduitsPageable(Pageable pageable) {
        return null;
    }
}
