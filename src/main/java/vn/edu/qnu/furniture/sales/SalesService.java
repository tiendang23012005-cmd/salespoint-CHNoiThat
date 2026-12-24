package vn.edu.qnu.furniture.sales;

import org.salespointframework.order.Cart;
import org.salespointframework.order.Order;
import org.salespointframework.useraccount.UserAccount;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dich vu xu ly nghiep vu ban hang (mau Facade).
 *
 * <p>Hop dong ban giao cho Luot 3 (Manh - CartService/CartController) va Luot 4 (Phao):</p>
 * <ul>
 *     <li>Kiem tra hop le gia &amp; so luong (BR-03), tinh tong phia may chu (BR-04).</li>
 *     <li>Kiem tra ton kho truoc khi hoan tat (BR-05), tu choi neu thieu hang (BR-06).</li>
 *     <li>Tru ton kho va luu Order/OrderLine trong cung mot giao dich (BR-07, BR-08).</li>
 *     <li>Chuyen trang thai don hop le OPEN -&gt; PAID -&gt; COMPLETED (BR-10).</li>
 * </ul>
 */
@Service
public class SalesService {

    /**
     * Xac nhan ban hang tu gio hang hien tai cho nhan vien dang dang nhap.
     *
     * @param cart   gio hang Salespoint chua cac dong CartItem
     * @param seller tai khoan nhan vien lap don (BR-09, GD-12)
     * @return don hang Salespoint trang thai COMPLETED khi thanh cong
     * @throws UnsupportedOperationException trong Luot 0 (se duoc cai dat o Luot 4)
     */
    @Transactional
    public Order checkout(Cart cart, UserAccount seller) {
        throw new UnsupportedOperationException(
                "Chức năng xác nhận bán hàng đang phát triển (Lượt 4 – Nguyễn Tấn Phao)."
        );
    }
}
