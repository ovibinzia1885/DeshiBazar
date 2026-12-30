import type { Order, OrderStatus, PaymentStatus } from '../lib/types'
import { Badge, type Tone } from './ui'

const ORDER: Record<OrderStatus, Tone> = { PENDING: 'amber', CONFIRMED: 'green', SHIPPED: 'green', DELIVERED: 'green', CANCELLED: 'red' }
const PAYMENT: Record<PaymentStatus, Tone> = { UNPAID: 'grey', SUBMITTED: 'amber', REJECTED: 'red', PAID: 'green', REFUND_DUE: 'amber', REFUNDED: 'grey' }

export const StatusBadge = ({ order }: { order: Order }) => <Badge tone={ORDER[order.status.value]}>{order.status.label}</Badge>
export const PaymentBadge = ({ order }: { order: Order }) => <Badge tone={PAYMENT[order.paymentStatus.value]}>{order.paymentStatus.label}</Badge>
