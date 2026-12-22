package com.ganmashop.controller;

import com.ganmashop.dto.CartProductDTO;
import com.ganmashop.entity.Product;
import com.ganmashop.entity.User;
import com.ganmashop.entity.Cart;
import com.ganmashop.service.CartService;
import com.ganmashop.service.ProductService;
import com.ganmashop.utils.BusinessException;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Objects;

/**
 * @author Jasonlzc
 * Date: 16/11/2024
 */
@Controller
@RequestMapping("/ganma")
public class CartController {

    // same fee as CheckoutController
    private static final double DELIVERY_FEE = 2.00;
    private static final int MAX_QUANTITY = 999;

    @Autowired
    private CartService cartService;

    @Autowired
    private ProductService productService;

    @GetMapping("/cart")
    public String showCartPage(Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("loggedInUser");
        if (Objects.isNull(user)) {
            redirectAttributes.addFlashAttribute("error", "You are required to login.");
            return "redirect:/auth/login";
        } else {
            model.addAttribute("isLoggedIn", true);
            try {
                // 首先查看当前用户有没有曾经把product添加进cart里
                List<Cart> cartItems = cartService.getCartItems(user.getId());

                List<CartProductDTO> cartProductDetails = cartItems.stream()
                        .map(cart -> {
                            Product product = productService.findProductById(cart.getProductId());
                            return new CartProductDTO(cart, product);
                        })
                        .toList();
                model.addAttribute("cartProductDetails", cartProductDetails);
                model.addAttribute("deliveryFee", DELIVERY_FEE);
                return "cart";
            } catch (Exception e) {
                model.addAttribute("error", e.getMessage());
                return "index";
            }
        }
    }

    @PostMapping("/cart/add")
    public String addToCart(
            String productId,
            int quantity,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        User user = (User) session.getAttribute("loggedInUser");
        if (Objects.isNull(user)) {
            redirectAttributes.addFlashAttribute("error", "You are required to login.");
            return "redirect:/auth/login";
        }

        try {
            // Retrieve the product details
            Product product = productService.findProductById(productId);

            // Create a new cart item
            Cart cart = new Cart();
            cart.setProductId(productId);
            cart.setUserId(user.getId());
            cart.setQuantity(quantity);
            cart.setPrice(product.getPrice());

            // Save or update cart item
            cartService.save(cart);

            redirectAttributes.addFlashAttribute("success", "Product added to cart successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to add product to cart: " + e.getMessage());
        }

        return "redirect:/ganma/cart"; // Redirect to the cart page
    }

    // Sets the quantity of a product already in the cart (addToCart only adds on top)
    @PostMapping("/cart/update")
    @ResponseBody
    public String updateQuantity(@RequestParam String productId, @RequestParam int quantity, HttpSession session) {
        User user = (User) session.getAttribute("loggedInUser");
        if (Objects.isNull(user)) {
            return "NOT_LOGGED_IN";
        }
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            return "INVALID_QUANTITY";
        }
        try {
            Cart cart = cartService.findCartByUserAndProduct(user.getId(), productId);
            if (Objects.isNull(cart)) {
                return "NOT_FOUND";
            }
            cart.setQuantity(quantity);
            cartService.updateCart(cart);
            return "SUCCESS";
        } catch (Exception e) {
            return "FAILED";
        }
    }

    @PostMapping("/cart/deleteSelected")
    public String deleteSelectedItems(@RequestParam("productIds") List<String> productIds, HttpSession session, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("loggedInUser");
        if (Objects.isNull(user)) {
            redirectAttributes.addFlashAttribute("error", "You are required to login.");
            return "redirect:/auth/login";
        }

        try {
            cartService.deleteSelectedItems(user.getId(), productIds);
            redirectAttributes.addFlashAttribute("success", "Selected items removed from the cart.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to delete selected items.");
        }

        return "redirect:/ganma/cart";
    }


}
