import type { SupportStatus } from './types'
import type { Tone } from '../components/ui'

export const SUPPORT_STATUS: Record<SupportStatus, { label: string; tone: Tone }> = {
  OPEN: { label: 'New', tone: 'amber' }, IN_PROGRESS: { label: 'We are working on it', tone: 'amber' },
  APPROVED: { label: 'Approved', tone: 'green' }, REJECTED: { label: 'Not approved', tone: 'red' }, CLOSED: { label: 'Closed', tone: 'grey' },
}
