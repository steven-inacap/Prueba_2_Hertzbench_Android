package cl.inacap.monitoriot
data class Reading(val temperature: Float, val threshold: Int, val actuatorOn: Boolean, val timestamp: Long = System.currentTimeMillis())
