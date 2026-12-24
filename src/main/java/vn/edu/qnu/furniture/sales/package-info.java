/**
 * Module gio hang, ban hang va tra cuu don (docs/class-glossary.md muc 1, 4, 5, 8, 9).
 * Dung Cart, CartItem, Order, OrderLine, OrderStatus (OPEN, PAID, COMPLETED, CANCELLED) cua Salespoint.
 * Luot 3 (Manh): CartService goi SalesService.checkout(Cart, UserAccount).
 * Luot 4 (Phao): cai dat than ham SalesService.checkout(...) (Facade, BR-03..BR-08, BR-10)
 * va Observer (OrderCompletedEvent, OrderCompletedListener).
 * Luot 5 (Manh): OrderQueryService (FR-12, EX-01, BR-09, GD-12).
 */
package vn.edu.qnu.furniture.sales;
