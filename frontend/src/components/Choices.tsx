import { Radio } from '@base-ui/react/radio'
import { RadioGroup } from '@base-ui/react/radio-group'
import type { ReactNode } from 'react'
import { cx } from './ui'

/** Buttons of which one can be chosen. */
export function Choices<T extends string | number>({ label, value, onChange, options, wide }:
  { label: string; value: T | null; onChange: (value: T) => void; wide?: boolean; options: { value: T; label: ReactNode; disabled?: boolean }[] }) {
  return (
    <RadioGroup aria-label={label} value={value} onValueChange={(v) => onChange(v as T)} className={wide ? 'grid gap-3' : 'flex flex-wrap gap-2'}>
      {options.map((o) => (
        <Radio.Root key={o.value} value={o.value} disabled={o.disabled} nativeButton render={<button type="button" />}
          className={cx('min-h-11 rounded-lg border border-stone-300 px-4 text-left hover:border-brand-600 data-checked:border-brand-600 data-checked:bg-brand-50 data-checked:ring-1 data-checked:ring-brand-600 data-disabled:border-stone-200 data-disabled:text-stone-400',
            wide ? 'py-3' : 'data-disabled:line-through')}>
          {o.label}
        </Radio.Root>
      ))}
    </RadioGroup>
  )
}
