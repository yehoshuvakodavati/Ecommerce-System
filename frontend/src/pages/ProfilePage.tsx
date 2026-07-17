import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { motion } from 'framer-motion'
import { User, Mail, Shield, Calendar, LogOut, Loader2, ArrowLeft } from 'lucide-react'
import AnimatedBackground from '../components/ui/AnimatedBackground'
import GlassCard from '../components/ui/GlassCard'
import { authService } from '../services/authService'
import type { User as UserType } from '../types/auth'

export default function ProfilePage() {
  const navigate = useNavigate()
  const [user, setUser] = useState<UserType | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    const loadProfile = async () => {
      try {
        const profile = await authService.getProfile()
        setUser(profile)
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Failed to load profile')
      } finally {
        setLoading(false)
      }
    }

    if (!authService.isAuthenticated()) {
      navigate('/login')
      return
    }

    loadProfile()
  }, [navigate])

  const handleLogout = async () => {
    await authService.logout()
    navigate('/login')
  }

  if (loading) {
    return (
      <div className="relative min-h-screen flex items-center justify-center">
        <AnimatedBackground />
        <Loader2 className="w-10 h-10 animate-spin text-brand-400" />
      </div>
    )
  }

  if (error || !user) {
    return (
      <div className="relative min-h-screen flex items-center justify-center p-4">
        <AnimatedBackground />
        <GlassCard className="text-center">
          <p className="text-red-400 mb-4">{error || 'Unable to load profile'}</p>
          <Link to="/login" className="text-brand-400 hover:text-brand-300">
            Go to login
          </Link>
        </GlassCard>
      </div>
    )
  }

  return (
    <div className="relative min-h-screen p-4 md:p-8">
      <AnimatedBackground />

      <div className="max-w-4xl mx-auto">
        <motion.div
          initial={{ opacity: 0, y: -20 }}
          animate={{ opacity: 1, y: 0 }}
          className="mb-6 flex items-center justify-between"
        >
          <Link to="/" className="flex items-center gap-2 text-gray-400 hover:text-white transition-colors">
            <ArrowLeft className="w-5 h-5" />
            Back
          </Link>
          <button
            onClick={handleLogout}
            className="flex items-center gap-2 px-4 py-2 rounded-xl bg-red-500/10 border border-red-500/20 text-red-400 hover:bg-red-500/20 transition-colors"
          >
            <LogOut className="w-4 h-4" />
            Logout
          </button>
        </motion.div>

        <GlassCard className="mb-6">
          <div className="flex items-center gap-6 mb-8">
            <div className="w-20 h-20 rounded-2xl bg-gradient-to-br from-brand-500 to-accent-purple flex items-center justify-center text-2xl font-bold text-white shadow-lg shadow-brand-500/30">
              {user.first_name?.[0]}{user.last_name?.[0]}
            </div>
            <div>
              <h1 className="text-2xl font-bold">{user.first_name} {user.last_name}</h1>
              <p className="text-gray-400">@{user.username}</p>
              <div className="flex items-center gap-2 mt-2">
                <span className={`px-2.5 py-0.5 rounded-full text-xs font-medium ${
                  user.role === 'ADMIN' ? 'bg-red-500/20 text-red-400' :
                  user.role === 'SELLER' ? 'bg-purple-500/20 text-purple-400' :
                  'bg-blue-500/20 text-blue-400'
                }`}>
                  {user.role}
                </span>
                {user.is_verified && (
                  <span className="px-2.5 py-0.5 rounded-full text-xs font-medium bg-emerald-500/20 text-emerald-400">
                    Verified
                  </span>
                )}
              </div>
            </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <InfoCard icon={Mail} label="Email" value={user.email} />
            <InfoCard icon={User} label="Phone" value={user.phone || 'Not provided'} />
            <InfoCard icon={Shield} label="Status" value={user.is_active ? 'Active' : 'Inactive'} />
            <InfoCard icon={Calendar} label="Member since" value={new Date(user.created_at).toLocaleDateString()} />
          </div>
        </GlassCard>
      </div>
    </div>
  )
}

function InfoCard({ icon: Icon, label, value }: { icon: typeof Mail; label: string; value: string }) {
  return (
    <div className="p-4 rounded-xl bg-white/5 border border-white/10">
      <div className="flex items-center gap-3 mb-2">
        <Icon className="w-4 h-4 text-brand-400" />
        <span className="text-sm text-gray-400">{label}</span>
      </div>
      <p className="font-medium text-white">{value}</p>
    </div>
  )
}
