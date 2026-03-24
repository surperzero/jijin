export interface NavItem {
  label: string
  to: string
  badge?: string
}

export interface MetricItem {
  label: string
  value: string
  tone?: 'neutral' | 'good' | 'alert'
  hint?: string
}

export interface SpotlightItem {
  title: string
  body: string
  meta?: string
}
