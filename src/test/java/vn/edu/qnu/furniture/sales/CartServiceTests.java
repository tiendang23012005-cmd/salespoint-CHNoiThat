package vn.edu.qnu.furniture.sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import javax.money.MonetaryAmount;

import org.junit.jupiter.api.Test;
import org.salespointframework.order.Cart;
import org.salespointframework.order.CartItem;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.qnu.furniture.catalog.FurnitureProduct;
import vn.edu.qnu.furniture.catalog.ProductService;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:test-furniture-cart;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class CartServiceTests {

    @Autowired
    private CartService cartService;

    @Autowired
    private ProductService productService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void tc03_01_employeeAddsActiveProductAndAccumulatesQuantityWithMenuCounter() throws Exception {
        FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow();
        MockHttpSession session = new MockHttpSession();

        // Them lan 1 tu /products voi so luong 2
        mockMvc.perform(post("/cart/add")
                        .session(session)
                        .with(csrf())
                        .with(user("employee").roles("EMPLOYEE"))
                        .param("productId", ch001.getId().toString())
                        .param("quantity", "2")
                        .param("redirectTo", "/products"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products"))
                .andExpect(flash().attribute("successMessage", containsString("CH-001")))
                .andExpect(flash().attribute("addedToCart", true));

        // Them lan 2 tu /products/{id} voi so luong 1 -> cong don thanh 3
        mockMvc.perform(post("/cart/add")
                        .session(session)
                        .with(csrf())
                        .with(user("employee").roles("EMPLOYEE"))
                        .param("productId", ch001.getId().toString())
                        .param("quantity", "1")
                        .param("redirectTo", "/products/" + ch001.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products/" + ch001.getId()));

        Cart cart = (Cart) session.getAttribute(CartService.CART_SESSION_KEY);
        assertThat(cart).isNotNull();
        assertThat(cart.getQuantity(ch001).getAmount().intValue()).isEqualTo(3);

        // Kiem tra trang /cart va so luong tren menu (3)
        mockMvc.perform(get("/cart")
                        .session(session)
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("CH-001")))
                .andExpect(content().string(containsString(" (3)")))
                .andExpect(content().string(containsString("4.350.000 ₫")));
    }

    @Test
    void tc03_02_serverCalculatesLineTotalsAndCartGrandTotalInVndBr04() throws Exception {
        FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow(); // 1.450.000 VND
        FurnitureProduct tb001 = productService.findByProductCode("TB-001").orElseThrow(); // 7.800.000 VND

        // Gio rong phai tra 0 VND (khong phai 0 EUR)
        Cart emptyCart = new Cart();
        MonetaryAmount zeroTotal = cartService.calculateTotal(emptyCart);
        assertThat(zeroTotal.getCurrency()).isEqualTo(FurnitureProduct.VND);
        assertThat(FurnitureProduct.toVndAmount(zeroTotal)).isZero();

        // Them 2 x CH-001 (2.900.000) + 1 x TB-001 (7.800.000) = 10.700.000 VND
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/cart/add")
                        .session(session)
                        .with(csrf())
                        .with(user("employee").roles("EMPLOYEE"))
                        .param("productId", ch001.getId().toString())
                        .param("quantity", "2"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/cart/add")
                        .session(session)
                        .with(csrf())
                        .with(user("employee").roles("EMPLOYEE"))
                        .param("productId", tb001.getId().toString())
                        .param("quantity", "1"))
                .andExpect(status().is3xxRedirection());

        Cart cart = (Cart) session.getAttribute(CartService.CART_SESSION_KEY);
        MonetaryAmount grandTotal = cartService.calculateTotal(cart);
        assertThat(grandTotal.getCurrency()).isEqualTo(FurnitureProduct.VND);
        assertThat(FurnitureProduct.toVndAmount(grandTotal)).isEqualTo(10700000L);

        mockMvc.perform(get("/cart")
                        .session(session)
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("2.900.000 ₫")))
                .andExpect(content().string(containsString("7.800.000 ₫")))
                .andExpect(content().string(containsString("10.700.000 ₫")));
    }

    @Test
    void tc03_03_rejectsNonPositiveOrInvalidQuantitiesBr01() throws Exception {
        FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow();
        Cart unitCart = new Cart();

        // Kiem tra truc tiep tai CartService (BR-01)
        assertThatThrownBy(() -> cartService.addItem(unitCart, ch001, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cartService.addItem(unitCart, ch001, -3))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(unitCart.isEmpty()).isTrue();

        // Kiem tra qua MockMvc voi 0, -2, 1.5, abc, rong
        MockHttpSession session = new MockHttpSession();
        for (String badQty : new String[] {"0", "-2", "1.5", "abc", ""}) {
            mockMvc.perform(post("/cart/add")
                            .session(session)
                            .with(csrf())
                            .with(user("employee").roles("EMPLOYEE"))
                            .param("productId", ch001.getId().toString())
                            .param("quantity", badQty))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/products"))
                    .andExpect(flash().attribute("errorMessage", containsString("số nguyên dương lớn hơn 0")));
        }

        // Them 1 dong hop le roi thu cap nhat so luong <= 0
        cartService.addItem(unitCart, ch001, 2);
        String itemId = unitCart.iterator().next().getId();
        session.setAttribute(CartService.CART_SESSION_KEY, unitCart);

        mockMvc.perform(post("/cart/update")
                        .session(session)
                        .with(csrf())
                        .with(user("employee").roles("EMPLOYEE"))
                        .param("itemId", itemId)
                        .param("quantity", "0"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart"))
                .andExpect(flash().attribute("errorMessage", containsString("số nguyên dương lớn hơn 0")));

        // So luong van giu nguyen 2
        assertThat(unitCart.getQuantity(ch001).getAmount().intValue()).isEqualTo(2);
    }

    @Test
    void tc03_04_blocksDiscontinuedProductFromBeingAddedToCartBr02() throws Exception {
        FurnitureProduct discontinued = productService.findByProductCode("CH-005").orElseThrow();
        assertThat(discontinued.isDiscontinued()).isTrue();

        Cart unitCart = new Cart();
        assertThatThrownBy(() -> cartService.addItem(unitCart, discontinued, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ngừng kinh doanh");
        assertThat(unitCart.isEmpty()).isTrue();

        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/cart/add")
                        .session(session)
                        .with(csrf())
                        .with(user("employee").roles("EMPLOYEE"))
                        .param("productId", discontinued.getId().toString())
                        .param("quantity", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products"))
                .andExpect(flash().attribute("errorMessage", containsString("ngừng kinh doanh")));

        Cart sessionCart = (Cart) session.getAttribute(CartService.CART_SESSION_KEY);
        assertThat(sessionCart == null || sessionCart.isEmpty()).isTrue();
    }

    @Test
    void tc03_05_updatesCartItemQuantityReplacingExactValueNotAccumulating() throws Exception {
        FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow();
        Cart cart = new Cart();
        cartService.addItem(cart, ch001, 2);
        String itemId = cart.iterator().next().getId();

        MockHttpSession session = new MockHttpSession();
        session.setAttribute(CartService.CART_SESSION_KEY, cart);

        // Tang tu 2 len 5 (phai la 5, khong phai 7)
        mockMvc.perform(post("/cart/update")
                        .session(session)
                        .with(csrf())
                        .with(user("employee").roles("EMPLOYEE"))
                        .param("itemId", itemId)
                        .param("quantity", "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart"))
                .andExpect(flash().attribute("successMessage", containsString("Đã cập nhật số lượng")));

        assertThat(cart.getQuantity(ch001).getAmount().intValue()).isEqualTo(5);
        assertThat(cart.getItem(itemId)).isPresent();
        assertThat(FurnitureProduct.toVndAmount(cartService.calculateTotal(cart))).isEqualTo(7250000L);

        // Giam tu 5 xuong 1
        mockMvc.perform(post("/cart/update")
                        .session(session)
                        .with(csrf())
                        .with(user("employee").roles("EMPLOYEE"))
                        .param("itemId", itemId)
                        .param("quantity", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart"));

        assertThat(cart.getQuantity(ch001).getAmount().intValue()).isEqualTo(1);
        assertThat(FurnitureProduct.toVndAmount(cartService.calculateTotal(cart))).isEqualTo(1450000L);
    }

    @Test
    void tc03_06_removesSingleItemFromCartAndRecalculatesTotal() throws Exception {
        FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow();
        FurnitureProduct tb001 = productService.findByProductCode("TB-001").orElseThrow();

        Cart cart = new Cart();
        cartService.addItem(cart, ch001, 2);
        cartService.addItem(cart, tb001, 1);

        String ch001ItemId = cart.stream()
                .filter(i -> i.getProduct().getId().equals(ch001.getId()))
                .findFirst()
                .map(CartItem::getId)
                .orElseThrow();

        MockHttpSession session = new MockHttpSession();
        session.setAttribute(CartService.CART_SESSION_KEY, cart);

        mockMvc.perform(post("/cart/remove")
                        .session(session)
                        .with(csrf())
                        .with(user("employee").roles("EMPLOYEE"))
                        .param("itemId", ch001ItemId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart"))
                .andExpect(flash().attribute("successMessage", containsString("Đã xóa sản phẩm")));

        assertThat(cart.size()).isEqualTo(1);
        assertThat(FurnitureProduct.toVndAmount(cartService.calculateTotal(cart))).isEqualTo(7800000L);
    }

    @Test
    void tc03_07_clearsEntireCartAndShowsEmptyState() throws Exception {
        FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow();
        FurnitureProduct tb001 = productService.findByProductCode("TB-001").orElseThrow();

        Cart cart = new Cart();
        cartService.addItem(cart, ch001, 2);
        cartService.addItem(cart, tb001, 1);

        MockHttpSession session = new MockHttpSession();
        session.setAttribute(CartService.CART_SESSION_KEY, cart);

        mockMvc.perform(post("/cart/clear")
                        .session(session)
                        .with(csrf())
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart"))
                .andExpect(flash().attribute("successMessage", containsString("Đã xóa toàn bộ")));

        assertThat(cart.isEmpty()).isTrue();
        assertThat(FurnitureProduct.toVndAmount(cartService.calculateTotal(cart))).isZero();

        mockMvc.perform(get("/cart")
                        .session(session)
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Giỏ hàng hiện đang trống")));
    }

    @Test
    void tc03_08_allowsQuantityExceedingStockWithWarningBadgeForTurn4Demo() throws Exception {
        FurnitureProduct tb004 = productService.findByProductCode("TB-004").orElseThrow(); // Ton kho mau = 1
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/cart/add")
                        .session(session)
                        .with(csrf())
                        .with(user("employee").roles("EMPLOYEE"))
                        .param("productId", tb004.getId().toString())
                        .param("quantity", "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("successMessage", containsString("TB-004")));

        mockMvc.perform(get("/cart")
                        .session(session)
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("TB-004")))
                .andExpect(content().string(containsString("Vượt tồn hiện tại (còn 1)")));
    }

    @Test
    void tc03_09_managerForbidden403OnAllCartEndpointsAndDoesNotSeeAddToCartButton() throws Exception {
        mockMvc.perform(get("/cart").with(user("manager").roles("MANAGER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/cart/add").with(csrf()).with(user("manager").roles("MANAGER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/cart/update").with(csrf()).with(user("manager").roles("MANAGER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/cart/remove").with(csrf()).with(user("manager").roles("MANAGER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/cart/clear").with(csrf()).with(user("manager").roles("MANAGER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/cart/checkout").with(csrf()).with(user("manager").roles("MANAGER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/products").with(user("manager").roles("MANAGER")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Thêm vào giỏ"))));
    }

    @Test
    void tc03_10_checkoutButtonHandlesEmptyCartAndCallsSalesServiceGracefully() throws Exception {
        MockHttpSession session = new MockHttpSession();

        // Gio rong -> bao loi tieng Viet, khong goi checkout
        mockMvc.perform(post("/cart/checkout")
                        .session(session)
                        .with(csrf())
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart"))
                .andExpect(flash().attribute("errorMessage",
                        "Giỏ hàng đang trống, vui lòng thêm sản phẩm trước khi xác nhận bán hàng."));

        // Gio co hang -> goi SalesService.checkout(Cart, UserAccount), bat gon UnsupportedOperationException (khong 500)
        FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow();
        Cart cart = new Cart();
        cartService.addItem(cart, ch001, 1);
        session.setAttribute(CartService.CART_SESSION_KEY, cart);

        mockMvc.perform(post("/cart/checkout")
                        .session(session)
                        .with(csrf())
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart"))
                .andExpect(flash().attribute("infoMessage", containsString("Lượt 4")));

        // Gio hang van duoc giu nguyen sau thong bao Luot 4
        assertThat(cart.size()).isEqualTo(1);
    }
}

