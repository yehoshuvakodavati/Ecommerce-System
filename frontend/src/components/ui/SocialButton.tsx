import { ReactNode } from 'react'

interface SocialButtonProps {
  icon: ReactNode
  label: string
  onClick?: () => void
}

export default function SocialButton({ icon, label, onClick }: SocialButtonProps) {
  return (
    <button
      type="button"
      onClick={onClick}
      className="btn-social"
    >
      {icon}
      <span>{label}</span>
    </button>
  )
}
