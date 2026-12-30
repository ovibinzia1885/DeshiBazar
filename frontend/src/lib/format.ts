const number = new Intl.NumberFormat('en-IN', { maximumFractionDigits: 2 })
const date = new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'short', year: 'numeric', timeZone: 'Asia/Dhaka' })
const dateTime = new Intl.DateTimeFormat('en-GB', { dateStyle: 'medium', timeStyle: 'short', timeZone: 'Asia/Dhaka' })

export const taka = (amount: number) => '৳' + number.format(amount)
export const day = (iso: string) => date.format(new Date(iso))
export const dayAndTime = (iso: string) => dateTime.format(new Date(iso))
export const discountPercent = (p: { price: number; discountPrice: number | null }) =>
  p.discountPrice === null ? 0 : Math.round(100 - (p.discountPrice * 100) / p.price)

/** The same rounding as the backend: exact to the poisha, half up. */
export const onlineCharge = (subtotal: number, percent: number) =>
  Math.floor((Math.round(subtotal * 100) * Math.round(percent * 100) + 5000) / 10000) / 100

/** Adds amounts without the small errors of decimal numbers. */
export const sum = (...amounts: number[]) => amounts.reduce((total, a) => total + Math.round(a * 100), 0) / 100

/** Only addresses inside this shop, so that a link cannot send somebody to another site after signing in. */
export const safeNext = (next: string | null) => (next && /^\/(?![/\\])/.test(next) ? next : '/')
