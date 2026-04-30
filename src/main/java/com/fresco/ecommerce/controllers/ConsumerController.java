package com.fresco.ecommerce.controllers;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.fresco.ecommerce.config.JwtUtil;
import com.fresco.ecommerce.models.*;
import com.fresco.ecommerce.repo.*;

@RestController
@RequestMapping("/api/auth/consumer")
public class ConsumerController {

    @Autowired private CartRepo cartRepo;
    @Autowired private CartProductRepo cartProductRepo;
    @Autowired private ProductRepo productRepo;
    @Autowired private UserRepo userRepo;
    @Autowired private JwtUtil jwtUtil;


    // --------------------------------------------------------------------
    // GET CART
    // --------------------------------------------------------------------
    @GetMapping("/cart")
    public ResponseEntity<Object> getCart() {

        Optional<Cart> cart = cartRepo.findByUserUsername(jwtUtil.getCurrentUser());

        if (cart.isPresent()) {
            return ResponseEntity.ok(cart.get());
        }

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
    }


    // --------------------------------------------------------------------
    // ADD PRODUCT TO CART
    // --------------------------------------------------------------------
    @PostMapping("/cart")
    public ResponseEntity<Object> addToCart(@RequestBody Product requestProduct) {

        Optional<Cart> cartOpt = cartRepo.findByUserUsername(jwtUtil.getCurrentUser());
        if (!cartOpt.isPresent()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
		}

        Cart cart = cartOpt.get();

        // Product must exist
        Optional<Product> productOpt = productRepo.findById(requestProduct.getProductId());
        if (!productOpt.isPresent())
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();

        Product product = productOpt.get();

        // Check if already in cart
        boolean exists = cart.getCartProducts()
                             .stream()
                             .anyMatch(cp -> cp.getProduct().getProductId() == product.getProductId());

        if (exists) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
		}

        // Add new cart-product with quantity 1
        CartProduct cp = new CartProduct();
        cp.setCart(cart);
        cp.setProduct(product);
        cp.setQuantity(1);

        cart.getCartProducts().add(cp);
        cartProductRepo.save(cp);

        return ResponseEntity.ok().build();
    }


    // --------------------------------------------------------------------
    // UPDATE CART PRODUCT QUANTITY
    // --------------------------------------------------------------------
    @PutMapping("/cart")
    public ResponseEntity<Object> updateCart(@RequestBody CartProduct requestCP) {

        int userId = userRepo.findByUsername(jwtUtil.getCurrentUser()).get().getUserId();
        int productId = requestCP.getProduct().getProductId();

        Optional<CartProduct> cpOpt = cartProductRepo.findByCartUserUserIdAndProductProductId(userId, productId);

        // If not in cart and quantity > 0 → ADD new entry
        if (!cpOpt.isPresent()) {

            if (requestCP.getQuantity() > 0) {
                CartProduct newCP = new CartProduct();
                newCP.setQuantity(requestCP.getQuantity());
                newCP.setProduct(productRepo.findById(productId).get());
                newCP.setCart(cartRepo.findByUserUsername(jwtUtil.getCurrentUser()).get());
                cartProductRepo.save(newCP);
                return ResponseEntity.ok().build();
            }

            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        // If exists
        CartProduct existingCP = cpOpt.get();

        // If quantity <= 0 → DELETE
        if (requestCP.getQuantity() <= 0) {
            cartProductRepo.delete(existingCP);
            return ResponseEntity.ok().build();
        }

        // Update quantity
        existingCP.setQuantity(requestCP.getQuantity());
        cartProductRepo.save(existingCP);

        return ResponseEntity.ok().build();
    }


    // --------------------------------------------------------------------
    // DELETE PRODUCT FROM CART
    // --------------------------------------------------------------------
    @DeleteMapping("/cart")
    public ResponseEntity<Object> deleteFromCart(@RequestBody Product requestProduct) {

        int userId = userRepo.findByUsername(jwtUtil.getCurrentUser()).get().getUserId();

        Optional<CartProduct> cpOpt = cartProductRepo.findByCartUserUserIdAndProductProductId(userId, requestProduct.getProductId());

        if (!cpOpt.isPresent()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
		}

        cartProductRepo.delete(cpOpt.get());
        return ResponseEntity.ok().build();
    }
}
