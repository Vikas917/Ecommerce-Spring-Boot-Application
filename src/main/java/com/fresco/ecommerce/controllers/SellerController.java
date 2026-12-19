package com.fresco.ecommerce.controllers;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.fresco.ecommerce.config.JwtUtil;
import com.fresco.ecommerce.models.Product;
import com.fresco.ecommerce.models.User;
import com.fresco.ecommerce.repo.CategoryRepo;
import com.fresco.ecommerce.repo.ProductRepo;
import com.fresco.ecommerce.repo.UserRepo;

@RestController
@RequestMapping("/api/auth/seller")
public class SellerController {

    @Autowired private ProductRepo productRepo;
    @Autowired private JwtUtil jwtUtil;
    @Autowired private UserRepo userRepo;
    @Autowired private CategoryRepo categoryRepo;


    // ---------------------------------------------------------------------
    // ADD PRODUCT
    // ---------------------------------------------------------------------
    @PostMapping("/product")
    public ResponseEntity<Object> addProduct(@RequestBody Product reqProduct) {

        // Fetch logged-in seller
        User seller = userRepo.findByUsername(jwtUtil.getCurrentUser()).get();

        // Fetch category by name
        reqProduct.setCategory(categoryRepo.findByCategoryName(reqProduct.getCategory().getCategoryName()).get());

        reqProduct.setSeller(seller);
        reqProduct.setProductId(null);

        Product saved = productRepo.saveAndFlush(reqProduct);

        // Build Location header
        HttpHeaders headers = new HttpHeaders();
        headers.set("Location", "http://localhost:8000/api/auth/seller/product/" + saved.getProductId());

        return new ResponseEntity<>(headers, HttpStatus.CREATED);
    }


    // ---------------------------------------------------------------------
    // GET ALL PRODUCTS OF THE SELLER
    // ---------------------------------------------------------------------
    @GetMapping("/product")
    public ResponseEntity<Object> getSellerProducts() {

        int sellerId = userRepo.findByUsername(jwtUtil.getCurrentUser()).get().getUserId();

        List<Product> products = productRepo.findBySellerUserId(sellerId);

        return new ResponseEntity<>(products, HttpStatus.OK);
    }


    // ---------------------------------------------------------------------
    // GET A SINGLE PRODUCT (seller must own it)
    // ---------------------------------------------------------------------
    @GetMapping("/product/{productId}")
    public ResponseEntity<Object> getProduct(@PathVariable Integer productId) {

        int sellerId = userRepo.findByUsername(jwtUtil.getCurrentUser()).get().getUserId();

        Optional<Product> product = productRepo.findBySellerUserIdAndProductId(sellerId, productId);

        return product.isPresent()
                ? new ResponseEntity<>(product.get(), HttpStatus.OK)
                : new ResponseEntity<>(HttpStatus.NOT_FOUND);
    }


    // ---------------------------------------------------------------------
    // UPDATE PRODUCT (seller must own it)
    // ---------------------------------------------------------------------
    @PutMapping("/product")
    public ResponseEntity<Object> updateProduct(@RequestBody Product reqProduct) {

        int sellerId = userRepo.findByUsername(jwtUtil.getCurrentUser()).get().getUserId();

        Optional<Product> existing = productRepo.findBySellerUserIdAndProductId(sellerId, reqProduct.getProductId());

        if (!existing.isPresent())
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);

        Product product = existing.get();

        product.setProductName(reqProduct.getProductName());
        product.setPrice(reqProduct.getPrice());
        product.setCategory(categoryRepo.findByCategoryName(reqProduct.getCategory().getCategoryName()).get());

        productRepo.saveAndFlush(product);
        return new ResponseEntity<>(HttpStatus.OK);
    }


    // ---------------------------------------------------------------------
    // DELETE PRODUCT (seller must own it)
    // ---------------------------------------------------------------------
    @DeleteMapping("/product/{productId}")
    public ResponseEntity<Object> deleteProduct(@PathVariable Integer productId) {

        int sellerId = userRepo.findByUsername(jwtUtil.getCurrentUser()).get().getUserId();

        Optional<Product> product = productRepo.findBySellerUserIdAndProductId(sellerId, productId);

        if (!product.isPresent())
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);

        productRepo.deleteById(productId);
		
        return new ResponseEntity<>(HttpStatus.OK);
    }
}
