interface PasswordStrengthProps {
  password: string
}

export default function PasswordStrength({ password }: PasswordStrengthProps) {
  const requirements = [
    { label: 'At least 8 characters', met: password.length >= 8 },
    { label: 'One uppercase letter', met: /[A-Z]/.test(password) },
    { label: 'One lowercase letter', met: /[a-z]/.test(password) },
    { label: 'One number', met: /\d/.test(password) },
    { label: 'One special character', met: /[@$!%*?&]/.test(password) },
  ]

  const strength = requirements.filter((r) => r.met).length
  const percentage = (strength / requirements.length) * 100

  const getColor = () => {
    if (strength <= 2) return 'bg-red-500'
    if (strength <= 3) return 'bg-yellow-500'
    if (strength <= 4) return 'bg-blue-500'
    return 'bg-emerald-500'
  }

  const getLabel = () => {
    if (strength <= 2) return 'Weak'
    if (strength <= 3) return 'Fair'
    if (strength <= 4) return 'Good'
    return 'Strong'
  }

  if (!password) return null

  return (
    <div className="space-y-2">
      <div className="flex items-center justify-between text-xs">
        <span className="text-gray-400">Password strength</span>
        <span className={`font-medium ${strength <= 2 ? 'text-red-400' : strength <= 3 ? 'text-yellow-400' : strength <= 4 ? 'text-blue-400' : 'text-emerald-400'}`}>
          {getLabel()}
        </span>
      </div>
      <div className="h-1.5 w-full rounded-full bg-white/10 overflow-hidden">
        <div
          className={`h-full transition-all duration-500 ${getColor()}`}
          style={{ width: `${percentage}%` }}
        />
      </div>
      <ul className="grid grid-cols-1 sm:grid-cols-2 gap-1">
        {requirements.map((req) => (
          <li
            key={req.label}
            className={`text-xs flex items-center gap-1.5 transition-colors duration-300 ${req.met ? 'text-emerald-400' : 'text-gray-500'}`}
          >
            <span className={`w-1 h-1 rounded-full ${req.met ? 'bg-emerald-400' : 'bg-gray-600'}`} />
            {req.label}
          </li>
        ))}
      </ul>
    </div>
  )
}
