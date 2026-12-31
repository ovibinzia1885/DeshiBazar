export interface Page<T> { items: T[]; page: number; size: number; total: number; pages: number }

export interface User {
  id: number; name: string; username: string; email: string | null; phone: string | null; admin: boolean; hasPassword: boolean
}
export interface Session { user: User | null; cartCount: number; googleLogin: boolean }

export type ProductType = 'PANJABI' | 'FABRIC' | 'WALLET' | 'BELT' | 'BAG'
export interface Subcategory { id: number; name: string; products: number }
export interface Category {
  id: number; name: string; slug: string; type: ProductType; image: string; subcategories: Subcategory[]
}

export type PaymentMethod = 'CASH_ON_DELIVERY' | 'BKASH' | 'NAGAD' | 'BANK_CARD'
export interface PaymentOption {
  method: PaymentMethod; label: string; online: boolean; mobile: boolean; available: boolean; number: string | null; test: boolean
}
export interface Catalog {
  categories: Category[]; districts: string[]; deliveryInsideDhaka: number; deliveryOutsideDhaka: number
  onlineChargePercent: number; payments: PaymentOption[]; couriers: Courier[]
}
export interface Courier { id: number; name: string; insideDhaka: number; outsideDhaka: number; active: boolean }

export interface ProductCard {
  id: number; name: string; image: string; price: number; discountPrice: number | null; effectivePrice: number
  byYard: boolean; inStock: boolean; rating: number; reviews: number; categoryName: string; subcategoryName: string | null
  stock: number; summary: string
}
export interface Home { slides: ProductCard[]; featured: ProductCard[] }

export interface Variant { id: number; colour: string; size: string; stock: number }
export interface Product {
  id: number; name: string; description: string; price: number; discountPrice: number | null; effectivePrice: number
  featured: boolean; type: ProductType; categoryId: number; categoryName: string; categorySlug: string
  subcategoryId: number | null; subcategoryName: string | null; images: string[]; spinImages: string[]; lengths: number[]; variants: Variant[]
  rating: number; reviews: number
}

export interface Review {
  id: number; productId: number; productName: string | null; customerName: string; rating: number; comment: string; createdAt: string
}
export interface Reviews { rating: number; total: number; page: Page<Review>; mine: Review | null; canReview: boolean }

export interface Advice { ai: boolean; reason: string; best: ProductCard | null; others: ProductCard[] }

export interface CartLine {
  id: number; productId: number; name: string; image: string; options: string; quantity: number
  unitPrice: number; lineTotal: number; available: boolean
}
export interface Cart { lines: CartLine[]; subtotal: number; count: number; canCheckout: boolean; hasFabric: boolean }

export interface Address {
  id: number; label: string; recipientName: string; phone: string; district: string; area: string; details: string; defaultAddress: boolean
}

export interface Choice<T extends string = string> { value: T; label: string }
export type OrderStatus = 'PENDING' | 'CONFIRMED' | 'SHIPPED' | 'DELIVERED' | 'CANCELLED'
export type PaymentStatus = 'UNPAID' | 'SUBMITTED' | 'REJECTED' | 'PAID' | 'REFUND_DUE' | 'REFUNDED'
export interface Order {
  id: number; orderNumber: string; status: Choice<OrderStatus>; paymentMethod: Choice<PaymentMethod>; paymentStatus: Choice<PaymentStatus>
  transactionId: string | null; customerName: string; customerEmail: string | null; recipientName: string; phone: string
  district: string; area: string; address: string; note: string | null; courier: string | null
  subtotal: number; deliveryFee: number; onlineCharge: number; total: number; createdAt: string
  items: { productId: number; name: string; image: string; options: string; quantity: number; unitPrice: number; lineTotal: number }[]
  nextStatuses: Choice<OrderStatus>[]; nextPaymentStatuses: Choice<PaymentStatus>[]
}

export type SupportStatus = 'OPEN' | 'IN_PROGRESS' | 'APPROVED' | 'REJECTED' | 'CLOSED'
export interface Support {
  id: number; type: 'COMPLAINT' | 'RETURN'; status: SupportStatus; orderNumber: string; orderId: number; customerName: string
  productName: string; reason: string; description: string; phone: string; answer: string | null; createdAt: string
}

export interface Dashboard {
  products: number; orders: number; customers: number; pendingOrders: number; paymentsToCheck: number; openRequests: number; defaultPassword: boolean; latestOrders: Order[]
}
export interface Customer { id: number; name: string; username: string; email: string | null; phone: string | null; createdAt: string }
export interface Settings {
  deliveryInsideDhaka: number; deliveryOutsideDhaka: number; onlineChargePercent: number; bkashNumber: string | null; nagadNumber: string | null
}
