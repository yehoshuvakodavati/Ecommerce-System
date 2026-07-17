import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link, useNavigate } from 'react-router-dom'
import { motion } from 'framer-motion'
import { User, Mail, Phone, Lock, Eye, EyeOff, Loader2, ArrowRight, Zap, Shield, Check } from 'lucide-react'
import AnimatedBackground from '../components/ui/AnimatedBackground'
import GlassCard from '../components/ui/GlassCard'
import FormInput from '../components/ui/FormInput'
import PasswordStrength from '../components/ui/PasswordStrength'
import { authService } from '../services/authService'
import type { SignupData } from '../types/auth'

export default function SignupPage() {
  const navigate = useNavigate()
  const [showPassword, setShowPassword] = useState(false)
  const [showConfirmPassword, setShowConfirmPassword] = useState(false)
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState(false)

  const {
    register,
    handleSubmit,
    watch,
    formState: { errors },
  } = useForm<SignupData>()

  const password = watch('password', '')

  const onSubmit = async (data: SignupData) => {
    setIsLoading(true)
    setError('')

    try {
      const response = await authService.signup(data)
      authService.storeTokens(response.access_token, response.refresh_token)
      setSuccess(true)
      setTimeout(() => navigate('/profile'), 1500)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Signup failed. Please try again.')
    } finally {
      setIsLoading(false)
    }
  }

  if (success) {
    return (
      <div className="relative min-h-screen flex items-center justify-center p-4">
        <AnimatedBackground />
        <motion.div
          initial={{ opacity: 0, scale: 0.9 }}
          animate={{ opacity: 1, scale: 1 }}
          className="text-center"
        >
          <div className="inline-flex items-center justify-center w-20 h-20 rounded-full bg-emerald-500/20 mb-6">
            <Check className="w-10 h-10 text-emerald-400" />
          </div>
          <h2 className="text-3xl font-bold mb-2">Account Created!</h2>
          <p className="text-gray-400">Welcome to CommerceFlow. Redirecting...</p>
        </motion.div>
      </div>
    )
  }

  return (
    <div className="relative min-h-screen flex items-center justify-center p-4 py-8">
      <AnimatedBackground />

      <div className="w-full max-w-lg">
        <motion.div
          initial={{ opacity: 0, y: -20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.6 }}
          className="text-center mb-6"
        >
          <div className="inline-flex items-center justify-center w-16 h-16 rounded-2xl bg-gradient-to-br from-brand-500 to-accent-purple mb-4 shadow-lg shadow-brand-500/30">
            <Zap className="w-8 h-8 text-white" />
          </div>
          <h1 className="text-3xl font-bold tracking-tight">
            Create your <span className="gradient-text">account</span>
          </h1>
          <p className="mt-2 text-gray-400">Join the future of e-commerce</p>
        </motion.div>

        <GlassCard>
          {error && (
            <motion.div
              initial={{ opacity: 0, height: 0 }}
              animate={{ opacity: 1, height: 'auto' }}
              className="mb-6 p-4 rounded-xl bg-red-500/10 border border-red-500/20 text-red-400 text-sm"
            >
              {error}
            </motion.div>
          )}

          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
            <div className="grid grid-cols-2 gap-4">
              <FormInput
                label="First name"
                icon={User}
                placeholder="John"
                error={errors.firstName?.message}
                {...register('firstName', { required: 'First name is required' })}
              />
              <FormInput
                label="Last name"
                icon={User}
                placeholder="Doe"
                error={errors.lastName?.message}
                {...register('lastName', { required: 'Last name is required' })}
              />
            </div>

            <FormInput
              label="Username"
              icon={User}
              placeholder="johndoe"
              error={errors.username?.message}
              {...register('username', {
                required: 'Username is required',
                minLength: { value: 3, message: 'Username must be at least 3 characters' },
                pattern: {
                  value: /^[a-zA-Z0-9_]+$/,
                  message: 'Only letters, numbers, and underscores',
                },
              })}
            />

            <FormInput
              label="Email"
              icon={Mail}
              type="email"
              placeholder="john@example.com"
              error={errors.email?.message}
              {...register('email', {
                required: 'Email is required',
                pattern: {
                  value: /^[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}$/i,
                  message: 'Please enter a valid email',
                },
              })}
            />

            <FormInput
              label="Phone number"
              icon={Phone}
              placeholder="+1234567890"
              error={errors.phone?.message}
              {...register('phone', {
                pattern: {
                  value: /^\+?[0-9]{7,20}$/,
                  message: 'Please enter a valid phone number',
                },
              })}
            />

            <div className="grid grid-cols-2 gap-4">
              <div className="relative">
                <FormInput
                  label="Password"
                  icon={Lock}
                  type={showPassword ? 'text' : 'password'}
                  placeholder="••••••••"
                  error={errors.password?.message}
                  {...register('password', {
                    required: 'Password is required',
                    pattern: {
                      value: /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[@$!%*?&])[A-Za-z\d@$!%*?&]{8,}$/,
                      message: 'Password does not meet requirements',
                    },
                  })}
                />
                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                  className="absolute right-4 top-[38px] text-gray-400 hover:text-white transition-colors"
                >
                  {showPassword ? <EyeOff className="w-5 h-5" /> : <Eye className="w-5 h-5" />}
                </button>
              </div>

              <div className="relative">
                <FormInput
                  label="Confirm"
                  icon={Lock}
                  type={showConfirmPassword ? 'text' : 'password'}
                  placeholder="••••••••"
                  error={errors.confirmPassword?.message}
                  {...register('confirmPassword', {
                    required: 'Please confirm your password',
                    validate: (value) => value === password || 'Passwords do not match',
                  })}
                />
                <button
                  type="button"
                  onClick={() => setShowConfirmPassword(!showConfirmPassword)}
                  className="absolute right-4 top-[38px] text-gray-400 hover:text-white transition-colors"
                >
                  {showConfirmPassword ? <EyeOff className="w-5 h-5" /> : <Eye className="w-5 h-5" />}
                </button>
              </div>
            </div>

            <PasswordStrength password={password} />

            <div>
              <label className="block text-sm font-medium text-gray-300 mb-1.5 ml-1">Account type</label>
              <select
                {...register('role', { required: 'Role is required' })}
                className="w-full px-4 py-3.5 rounded-xl bg-white/5 border border-white/10 text-white outline-none focus:border-brand-500/50 focus:bg-white/[0.07] input-glow appearance-none cursor-pointer"
              >
                <option value="CUSTOMER" className="bg-dark-800">Customer</option>
                <option value="SELLER" className="bg-dark-800">Seller</option>
                <option value="ADMIN" className="bg-dark-800">Admin</option>
              </select>
              {errors.role && <p className="text-sm text-red-400 mt-1 ml-1">{errors.role.message}</p>}
            </div>

            <label className="flex items-start gap-3 cursor-pointer group p-1">
              <input
                type="checkbox"
                {...register('agreedToTerms', { required: 'You must agree to the terms' })}
                className="mt-1 w-4 h-4 rounded border-white/20 bg-white/5 text-brand-500 focus:ring-brand-500/50"
              />
              <span className="text-sm text-gray-400 group-hover:text-gray-300 transition-colors">
                I agree to the{' '}
                <Link to="/terms" className="text-brand-400 hover:text-brand-300">Terms of Service</Link>
                {' '}and{' '}
                <Link to="/privacy" className="text-brand-400 hover:text-brand-300">Privacy Policy</Link>
              </span>
            </label>
            {errors.agreedToTerms && <p className="text-sm text-red-400 ml-1 -mt-3">{errors.agreedToTerms.message}</p>}

            <motion.button
              whileHover={{ scale: 1.01 }}
              whileTap={{ scale: 0.99 }}
              type="submit"
              disabled={isLoading}
              className="w-full btn-primary py-3.5 flex items-center justify-center gap-2 disabled:opacity-70 mt-6"
            >
              {isLoading ? (
                <Loader2 className="w-5 h-5 animate-spin" />
              ) : (
                <>
                  Create account <ArrowRight className="w-4 h-4" />
                </>
              )}
            </motion.button>
          </form>

          <div className="mt-6 flex items-center justify-center gap-2 text-xs text-gray-500">
            <Shield className="w-4 h-4" />
            <span>Secured with enterprise-grade encryption</span>
          </div>
        </GlassCard>

        <motion.p
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          transition={{ delay: 0.4 }}
          className="mt-6 text-center text-sm text-gray-500"
        >
          Already have an account?{' '}
          <Link to="/login" className="text-brand-400 hover:text-brand-300 font-medium transition-colors">
            Sign in
          </Link>
        </motion.p>
      </div>
    </div>
  )
}
