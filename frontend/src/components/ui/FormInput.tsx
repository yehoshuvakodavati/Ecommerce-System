import { forwardRef, InputHTMLAttributes } from 'react'
import { LucideIcon } from 'lucide-react'

interface FormInputProps extends InputHTMLAttributes<HTMLInputElement> {
  label: string
  icon: LucideIcon
  error?: string
}

const FormInput = forwardRef<HTMLInputElement, FormInputProps>(
  ({ label, icon: Icon, error, className = '', ...props }, ref) => {
    return (
      <div className={`space-y-1.5 ${className}`}>
        <label className="block text-sm font-medium text-gray-300 ml-1">
          {label}
        </label>
        <div className="relative group">
          <Icon className="absolute left-4 top-1/2 -translate-y-1/2 w-5 h-5 text-gray-400 transition-colors group-focus-within:text-brand-400" />
          <input
            ref={ref}
            className={`
              w-full pl-12 pr-4 py-3.5 rounded-xl
              bg-white/5 border border-white/10
              text-white placeholder-gray-500
              outline-none transition-all duration-300
              focus:border-brand-500/50 focus:bg-white/[0.07]
              input-glow
              ${error ? 'border-red-500/50 focus:border-red-500' : ''}
            `}
            {...props}
          />
        </div>
        {error && (
          <p className="text-sm text-red-400 ml-1 animate-pulse">{error}</p>
        )}
      </div>
    )
  }
)

FormInput.displayName = 'FormInput'

export default FormInput
