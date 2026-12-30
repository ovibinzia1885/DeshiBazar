import { AlertDialog } from '@base-ui/react/alert-dialog'
import { Dialog as BaseDialog } from '@base-ui/react/dialog'
import { Field as BaseField } from '@base-ui/react/field'
import { NumberField } from '@base-ui/react/number-field'
import { Select as BaseSelect } from '@base-ui/react/select'
import { Toast } from '@base-ui/react/toast'
import { Check, ChevronDown, ChevronLeft, ChevronRight, LoaderCircle, Minus, Plus, Star, X } from 'lucide-react'
import { useEffect, useState, type ComponentProps, type FormEvent, type ReactNode } from 'react'
import { Link } from 'react-router'
import { ApiError } from '../lib/api'
import type { Page } from '../lib/types'

export const cx = (...classes: (string | false | null | undefined)[]) => classes.filter(Boolean).join(' ')

// ---- Buttons ----

const BUTTON = {
  primary: 'bg-brand-600 text-white hover:bg-brand-700',
  accent: 'bg-holud-400 text-brand-900 hover:bg-holud-500',
  outline: 'border border-stone-300 bg-white text-stone-800 hover:border-brand-600 hover:text-brand-700',
  danger: 'bg-red-700 text-white hover:bg-red-800',
  quiet: 'text-brand-700 hover:bg-brand-50',
}
type Look = { look?: keyof typeof BUTTON; small?: boolean }
const buttonClass = ({ look = 'primary', small }: Look, extra?: string) =>
  cx('inline-flex items-center justify-center gap-2 rounded-lg font-semibold whitespace-nowrap transition-colors disabled:cursor-not-allowed disabled:opacity-50',
    small ? 'min-h-9 px-3 text-sm' : 'min-h-11 px-5', BUTTON[look], extra)

export function Button({ look, small, busy, className, children, disabled, ...rest }: Look & { busy?: boolean } & ComponentProps<'button'>) {
  return (
    <button type="button" {...rest} disabled={disabled || busy} className={buttonClass({ look, small }, className)}>
      {busy && <LoaderCircle className="size-4 animate-spin" aria-hidden />}
      {children}
    </button>
  )
}

export function ButtonLink({ look, small, className, ...rest }: Look & ComponentProps<typeof Link>) {
  return <Link {...rest} className={buttonClass({ look, small }, className)} />
}

// ---- Forms ----

const CONTROL =
  'block w-full min-h-11 rounded-lg border border-stone-300 bg-white px-3 py-2 text-stone-900 placeholder:text-stone-400 hover:border-stone-400 focus:border-brand-600 focus:outline-2 focus:-outline-offset-1 focus:outline-brand-600 data-invalid:border-red-600'

type FieldProps = { label: string; required?: boolean; hint?: ReactNode; error?: string; className?: string }

function Wrapper({ label, required, hint, error, className, children, nativeLabel = true }: FieldProps & { children: ReactNode; nativeLabel?: boolean }) {
  return (
    <BaseField.Root invalid={!!error} className={cx('flex flex-col gap-1.5', className)}>
      <BaseField.Label nativeLabel={nativeLabel} render={nativeLabel ? undefined : <div />} className="font-medium text-stone-700">{label}{required && <span aria-hidden className="text-red-700"> *</span>}</BaseField.Label>
      {children}
      {hint && <BaseField.Description className="text-sm text-stone-500">{hint}</BaseField.Description>}
      <BaseField.Error match={!!error} className="text-sm font-medium text-red-700">{error}</BaseField.Error>
    </BaseField.Root>
  )
}

export function Input({ label, hint, error, className, required, ...rest }: FieldProps & Omit<ComponentProps<'input'>, 'className'>) {
  return (
    <Wrapper {...{ label, required, hint, error, className }}>
      <BaseField.Control {...rest} aria-required={required} className={CONTROL} />
    </Wrapper>
  )
}

export function Textarea({ label, hint, error, className, required, rows = 4, ...rest }: FieldProps & Omit<ComponentProps<'textarea'>, 'className'>) {
  return (
    <Wrapper {...{ label, required, hint, error, className }}>
      <BaseField.Control render={<textarea {...rest} aria-required={required} rows={rows} />} className={CONTROL} />
    </Wrapper>
  )
}

export interface Option { value: string; label: string }

/** With hideLabel the label is only read by screen readers. */
export function Select({ label, required, hint, error, className, hideLabel, options, value, defaultValue, onChange, name, placeholder = 'Choose', disabled }:
  FieldProps & { hideLabel?: boolean; options: Option[]; value?: string; defaultValue?: string; onChange?: (value: string) => void; name?: string; placeholder?: string; disabled?: boolean }) {
  const select = (
    <BaseSelect.Root<string> items={options} name={name} disabled={disabled}
      {...(value === undefined ? { defaultValue: defaultValue || null } : { value: value || null })}
      onValueChange={(v) => onChange?.(v ?? '')}>
      <BaseSelect.Trigger aria-required={required} aria-label={hideLabel ? label : undefined}
        className={cx(CONTROL, 'flex items-center justify-between gap-2 text-left data-disabled:opacity-50')}>
        <BaseSelect.Value className="truncate data-placeholder:text-stone-400" placeholder={placeholder} />
        <BaseSelect.Icon><ChevronDown className="size-4 text-stone-500" aria-hidden /></BaseSelect.Icon>
      </BaseSelect.Trigger>
      <BaseSelect.Portal>
        <BaseSelect.Positioner className="z-50 outline-none" sideOffset={4} alignItemWithTrigger={false}>
          <BaseSelect.Popup className="max-h-(--available-height) min-w-(--anchor-width) overflow-y-auto rounded-lg border border-stone-200 bg-white py-1 shadow-lg outline-none">
            {options.map((o) => (
              <BaseSelect.Item key={o.value} value={o.value}
                className="grid min-h-10 grid-cols-[1rem_1fr] items-center gap-2 px-3 py-1.5 outline-none data-highlighted:bg-brand-50 data-highlighted:text-brand-900">
                <BaseSelect.ItemIndicator className="col-start-1"><Check className="size-4" aria-hidden /></BaseSelect.ItemIndicator>
                <BaseSelect.ItemText className="col-start-2">{o.label}</BaseSelect.ItemText>
              </BaseSelect.Item>
            ))}
          </BaseSelect.Popup>
        </BaseSelect.Positioner>
      </BaseSelect.Portal>
    </BaseSelect.Root>
  )
  return hideLabel ? <div className={className}>{select}</div> : <Wrapper {...{ label, required, hint, error, className }} nativeLabel={false}>{select}</Wrapper>
}

export function Quantity({ value, onChange, max = 20, label, disabled }:
  { value: number; onChange: (value: number) => void; max?: number; label: string; disabled?: boolean }) {
  const step = 'grid size-11 place-items-center hover:bg-brand-50 data-disabled:opacity-40'
  return (
    <NumberField.Root value={value} min={1} max={Math.max(1, max)} disabled={disabled} onValueChange={(v) => v !== null && onChange(v)}>
      <NumberField.Group className="inline-flex overflow-hidden rounded-lg border border-stone-300">
        <NumberField.Decrement className={step} aria-label="One less"><Minus className="size-4" aria-hidden /></NumberField.Decrement>
        <NumberField.Input aria-label={label} className="w-12 border-x border-stone-300 text-center tabular-nums focus:outline-2 focus:-outline-offset-2 focus:outline-brand-600" />
        <NumberField.Increment className={step} aria-label="One more"><Plus className="size-4" aria-hidden /></NumberField.Increment>
      </NumberField.Group>
    </NumberField.Root>
  )
}

type FormState = { busy: boolean; message: string; fields: Record<string, string> }

/** Sends a form once, and keeps the error messages of the backend for its fields. */
export function useSubmit() {
  const [state, setState] = useState<FormState>({ busy: false, message: '', fields: {} })
  async function run(action: () => Promise<unknown>) {
    if (state.busy) return
    setState({ busy: true, message: '', fields: {} })
    try {
      await action()
      setState({ busy: false, message: '', fields: {} })
    } catch (e) {
      if (!(e instanceof ApiError)) console.error(e)
      setState(e instanceof ApiError ? { busy: false, message: e.message, fields: e.fields }
        : { busy: false, message: 'Something went wrong. Please try again.', fields: {} })
    }
  }
  /** For onSubmit: gives the text values of the form by name. */
  const onSubmit = (action: (values: Record<string, string>, form: HTMLFormElement) => Promise<unknown>) => (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    e.stopPropagation()
    const form = e.currentTarget
    const values = Object.fromEntries([...new FormData(form)].map(([k, v]) => [k, String(v)]))
    void run(() => action(values, form))
  }
  return { ...state, run, onSubmit }
}

export function FormMessage({ children }: { children?: ReactNode }) {
  return children ? <Notice tone="red" role="alert">{children}</Notice> : null
}

// ---- Messages ----

const TONES = {
  green: 'bg-brand-50 text-brand-900', amber: 'bg-holud-100 text-amber-950', red: 'bg-red-50 text-red-900', grey: 'bg-stone-100 text-stone-700',
}
export type Tone = keyof typeof TONES

export function Notice({ tone = 'grey', children, className, ...rest }: { tone?: Tone } & ComponentProps<'div'>) {
  return <div {...rest} className={cx('rounded-lg px-4 py-3', TONES[tone], className)}>{children}</div>
}

export function Badge({ tone = 'grey', children }: { tone?: Tone; children: ReactNode }) {
  return <span className={cx('inline-block rounded-md px-2 py-0.5 text-sm font-semibold whitespace-nowrap', TONES[tone])}>{children}</span>
}

const toasts = Toast.createToastManager()
export const notify = (title: string, isError = false) => void toasts.add({ title, type: isError ? 'error' : 'success', timeout: 4000 })
export const notifyError = (e: unknown) => notify(e instanceof ApiError ? e.message : 'Something went wrong. Please try again.', true)

export function ToastProvider({ children }: { children: ReactNode }) {
  return (
    <Toast.Provider toastManager={toasts}>
      {children}
      <Toast.Portal>
        <Toast.Viewport className="fixed inset-x-4 bottom-4 z-60 mx-auto flex max-w-sm flex-col gap-2 sm:right-4 sm:left-auto sm:mx-0 sm:w-96">
          <ToastList />
        </Toast.Viewport>
      </Toast.Portal>
    </Toast.Provider>
  )
}

function ToastList() {
  return Toast.useToastManager().toasts.map((t) => (
    <Toast.Root key={t.id} toast={t}
      className={cx('flex items-center gap-3 rounded-lg px-4 py-3 text-white shadow-lg transition-opacity data-ending-style:opacity-0 data-starting-style:opacity-0', t.type === 'error' ? 'bg-red-800' : 'bg-brand-900')}>
      <Toast.Title className="flex-1 font-medium text-white" />
      <Toast.Close aria-label="Close" className="-mr-2 grid size-9 place-items-center rounded-md hover:bg-white/15"><X className="size-4" aria-hidden /></Toast.Close>
    </Toast.Root>
  ))
}

// ---- Dialogs ----

const BACKDROP = 'fixed inset-0 z-40 bg-stone-900/50 transition-opacity data-ending-style:opacity-0 data-starting-style:opacity-0'
const POPUP = 'fixed top-1/2 left-1/2 z-50 max-h-[92dvh] w-[calc(100vw-2rem)] -translate-1/2 overflow-y-auto rounded-xl bg-white p-6 shadow-xl transition-opacity outline-none data-ending-style:opacity-0 data-starting-style:opacity-0'

export function Dialog({ open, onClose, title, children }: { open: boolean; onClose: () => void; title: string; children: ReactNode }) {
  return (
    <BaseDialog.Root open={open} onOpenChange={(o) => !o && onClose()}>
      <BaseDialog.Portal>
        <BaseDialog.Backdrop className={BACKDROP} />
        <BaseDialog.Popup className={cx(POPUP, 'max-w-xl')}>
          <div className="mb-4 flex items-start justify-between gap-4">
            <BaseDialog.Title className="text-xl font-bold">{title}</BaseDialog.Title>
            <BaseDialog.Close aria-label="Close" className="-mt-2 -mr-2 grid size-11 place-items-center rounded-lg hover:bg-stone-100"><X className="size-5" aria-hidden /></BaseDialog.Close>
          </div>
          {children}
        </BaseDialog.Popup>
      </BaseDialog.Portal>
    </BaseDialog.Root>
  )
}

/** A button that asks before it does something that cannot be undone. */
export function ConfirmButton({ title, text, action, onConfirm, children, ...button }:
  { title: string; text: string; action: string; onConfirm: () => Promise<unknown> } & Omit<ComponentProps<typeof Button>, 'action'>) {
  const [open, setOpen] = useState(false)
  const [busy, setBusy] = useState(false)
  async function confirm() {
    setBusy(true)
    try {
      await onConfirm()
      setOpen(false)
    } catch (e) {
      notifyError(e)
    } finally {
      setBusy(false)
    }
  }
  return (
    <AlertDialog.Root open={open} onOpenChange={setOpen}>
      <AlertDialog.Trigger render={<Button {...button} />}>{children}</AlertDialog.Trigger>
      <AlertDialog.Portal>
        <AlertDialog.Backdrop className={BACKDROP} />
        <AlertDialog.Popup className={cx(POPUP, 'max-w-md')}>
          <AlertDialog.Title className="text-xl font-bold">{title}</AlertDialog.Title>
          <AlertDialog.Description className="mt-2 text-stone-600">{text}</AlertDialog.Description>
          <div className="mt-6 flex justify-end gap-3">
            <AlertDialog.Close render={<Button look="outline" />}>Keep</AlertDialog.Close>
            <Button look="danger" busy={busy} onClick={confirm}>{action}</Button>
          </div>
        </AlertDialog.Popup>
      </AlertDialog.Portal>
    </AlertDialog.Root>
  )
}

// ---- Page parts ----

export function PageTitle({ children }: { children: string }) {
  useEffect(() => {
    document.title = `${children} | DeshiBazar`
  }, [children])
  return <h1 className="text-2xl font-bold sm:text-3xl">{children}</h1>
}

export function Loading() {
  return <div role="status" className="grid min-h-60 place-items-center text-stone-500"><LoaderCircle className="size-8 animate-spin" aria-label="Loading" /></div>
}

/** Shows that something is loading or could not be loaded. */
export function Waiting({ query }: { query: { error: Error | null; refetch: () => unknown } }) {
  if (!query.error) return <Loading />
  const missing = query.error instanceof ApiError && query.error.status === 404
  return (
    <Empty page={missing} title={missing ? 'We could not find this page' : 'This could not be loaded'} text={missing ? 'It may have been removed.' : query.error.message}>
      {missing ? <ButtonLink to="/products">See all products</ButtonLink> : <Button onClick={() => query.refetch()}>Try again</Button>}
    </Empty>
  )
}

/** With page it stands for the whole page, and its title is the title of the page. */
export function Empty({ title, text, children, page }: { title: string; text?: string; children?: ReactNode; page?: boolean }) {
  return (
    <div className="flex flex-col items-center gap-3 rounded-xl bg-stone-50 px-6 py-14 text-center">
      {page ? <PageTitle>{title}</PageTitle> : <h2 className="text-xl font-bold">{title}</h2>}
      {text && <p className="max-w-prose text-stone-600">{text}</p>}
      {children && <div className="mt-2 flex flex-wrap justify-center gap-3">{children}</div>}
    </div>
  )
}

export function Stars({ rating, reviews }: { rating: number; reviews?: number }) {
  return (
    <span className="inline-flex items-center gap-1.5 text-sm text-stone-600">
      <span className="inline-flex" role="img" aria-label={`${rating.toFixed(1)} of 5 stars`}>
        {[1, 2, 3, 4, 5].map((n) => (
          <Star key={n} aria-hidden className={cx('size-4', n <= Math.round(rating) ? 'fill-holud-400 text-holud-500' : 'fill-stone-200 text-stone-300')} />
        ))}
      </span>
      {reviews !== undefined && <span>({reviews})</span>}
    </span>
  )
}

/** Page numbers start at 0. */
export function Pager({ page, pages, onChange, always }: { always?: boolean; page: number; pages: number; onChange: (page: number) => void }) {
  if (pages <= 1 && !always) return null
  const shown = [...new Set([0, page - 1, page, page + 1, pages - 1])].filter((p) => p >= 0 && p < pages)
  const item = 'grid size-11 place-items-center rounded-lg border tabular-nums disabled:opacity-40'
  return (
    <nav aria-label="Pages" className="flex flex-wrap items-center gap-1.5">
      <button type="button" aria-label="Previous page" disabled={page === 0} onClick={() => onChange(page - 1)} className={cx(item, 'border-stone-300')}><ChevronLeft className="size-5" aria-hidden /></button>
      {shown.map((p, i) => (
        <span key={p} className="flex items-center gap-1.5">
          {i > 0 && p - shown[i - 1] > 1 && <span aria-hidden>…</span>}
          <button type="button" aria-label={`Page ${p + 1}`} aria-current={p === page ? 'page' : undefined} onClick={() => onChange(p)}
            className={cx(item, p === page ? 'border-brand-600 bg-brand-600 font-semibold text-white' : 'border-stone-300 hover:border-brand-600')}>{p + 1}</button>
        </span>
      ))}
      <button type="button" aria-label="Next page" disabled={page >= pages - 1} onClick={() => onChange(page + 1)} className={cx(item, 'border-stone-300')}><ChevronRight className="size-5" aria-hidden /></button>
    </nav>
  )
}

/** Which products are shown, and the page numbers, also when everything fits on one page. */
export function ListPager({ list, onChange, children }: { list: Pick<Page<unknown>, 'items' | 'page' | 'size' | 'total' | 'pages'>; onChange: (page: number) => void; children?: ReactNode }) {
  if (list.total === 0) return null
  const first = list.page * list.size + 1
  return (
    <div className="flex flex-wrap items-center justify-between gap-4 border-t border-stone-200 pt-5">
      <p className="text-stone-600">Showing {first} to {first + list.items.length - 1} of {list.total}</p>
      <Pager always page={list.page} pages={list.pages} onChange={onChange} />
      {children}
    </div>
  )
}

export function Card({ title, children, className, action }: { title?: string; children: ReactNode; className?: string; action?: ReactNode }) {
  return (
    <section className={cx('rounded-xl border border-stone-200 bg-white p-5', className)}>
      {title && <div className="mb-4 flex flex-wrap items-center justify-between gap-3"><h2 className="text-lg font-bold">{title}</h2>{action}</div>}
      {children}
    </section>
  )
}
