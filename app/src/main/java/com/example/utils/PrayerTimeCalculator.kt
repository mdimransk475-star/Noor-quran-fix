package com.example.utils

import android.icu.util.IslamicCalendar
import com.example.model.HijriDateInfo
import com.example.model.PrayerTimesData
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

object PrayerTimeCalculator {

  private const val KAABA_LAT = 21.422487
  private const val KAABA_LON = 39.826206

  fun toBengaliDigits(input: Int): String = toBengaliDigits(input.toString())

  fun toBengaliDigits(input: String): String {
    val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    return buildString {
      for (ch in input) {
        if (ch in '0'..'9') append(bnDigits[ch - '0']) else append(ch)
      }
    }
  }

  fun calculateQiblaBearing(lat: Double, lon: Double): Float {
    val lat1 = Math.toRadians(lat)
    val lon1 = Math.toRadians(lon)
    val lat2 = Math.toRadians(KAABA_LAT)
    val lon2 = Math.toRadians(KAABA_LON)
    val dLon = lon2 - lon1
    val y = sin(dLon) * cos(lat2)
    val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
    val bearing = Math.toDegrees(atan2(y, x))
    return ((bearing + 360.0) % 360.0).toFloat()
  }

  fun calculatePrayerTimes(
    latitude: Double,
    longitude: Double,
    timeZoneHours: Double,
    cityLabelBn: String,
    cityLabelEn: String,
  ): PrayerTimesData {
    val cal = Calendar.getInstance()
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1
    val day = cal.get(Calendar.DAY_OF_MONTH)

    val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)
    val d = jd - 2451545.0

    val g = fixAngle(357.529 + 0.98560028 * d)
    val q = fixAngle(280.459 + 0.98564736 * d)
    val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g))
    val e = 23.439 - 0.00000036 * d
    val decl = darcsin(dsin(e) * dsin(l))
    val ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0
    val eqTime = q / 15.0 - fixHour(ra)

    val transit = fixHour(12.0 + timeZoneHours - longitude / 15.0 - eqTime)

    // Using University of Islamic Sciences, Karachi (Fajr 18 deg, Isha 18 deg) - widely used in South Asia/BD
    val fajrTime = transit - sunAngleTime(18.0, latitude, decl)
    val sunriseTime = transit - sunAngleTime(0.833, latitude, decl)
    val dhuhrTime = transit + (2.0 / 60.0)
    val asrTime = transit + asrAngleTime(1.0, latitude, decl) // Standard Shafi/MWL; +1..2min clean
    val maghribTime = transit + sunAngleTime(0.833, latitude, decl)
    val ishaTime = transit + sunAngleTime(18.0, latitude, decl)

    val nowHours =
      cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0 + cal.get(Calendar.SECOND) / 3600.0

    val times =
      listOf(
        "fajr" to fajrTime,
        "sunrise" to sunriseTime,
        "dhuhr" to dhuhrTime,
        "asr" to asrTime,
        "maghrib" to maghribTime,
        "isha" to ishaTime,
      )
    val nextEntry = times.firstOrNull { it.second > nowHours } ?: ("fajr" to (fajrTime + 24.0))
    val diffMinutes = ((nextEntry.second - nowHours) * 60).toInt().coerceAtLeast(1)
    val h = diffMinutes / 60
    val m = diffMinutes % 60

    val countdownBn =
      if (h > 0) "${toBengaliDigits(h)} ঘন্টা ${toBengaliDigits(m)} মিনিট বাকি"
      else "${toBengaliDigits(m)} মিনিট বাকি"
    val countdownEn = if (h > 0) "in ${h}h ${m}m" else "in ${m}m"

    return PrayerTimesData(
      cityLabelBn = cityLabelBn,
      cityLabelEn = cityLabelEn,
      latitude = latitude,
      longitude = longitude,
      fajr = formatHours(fajrTime),
      sunrise = formatHours(sunriseTime),
      dhuhr = formatHours(dhuhrTime),
      asr = formatHours(asrTime),
      maghrib = formatHours(maghribTime),
      isha = formatHours(ishaTime),
      nextPrayerKey = nextEntry.first,
      countdownTextBn = countdownBn,
      countdownTextEn = countdownEn,
      suhoorEnd = formatHours(fajrTime - (5.0 / 60.0)),
      iftarTime = formatHours(maghribTime),
    )
  }

  fun getCurrentHijriDate(): HijriDateInfo {
    val islamic = IslamicCalendar()
    val day = islamic.get(IslamicCalendar.DAY_OF_MONTH)
    val monthIdx = islamic.get(IslamicCalendar.MONTH) // 0-indexed (0 = Muharram, 8 = Ramadan)
    val year = islamic.get(IslamicCalendar.YEAR)

    val monthsBn =
      listOf(
        "মুহাররম",
        "সফর",
        "রবিউল আউয়াল",
        "রবিউস সানি",
        "জুমাদাল উলা",
        "জুমাদাস সানি",
        "রজব",
        "শাবান",
        "রমজান",
        "শাওয়াল",
        "জিলক্বদ",
        "জিলহজ্জ",
      )
    val monthsEn =
      listOf(
        "Muharram",
        "Safar",
        "Rabi' al-Awwal",
        "Rabi' al-Thani",
        "Jumada al-Ula",
        "Jumada al-Akhirah",
        "Rajab",
        "Sha'ban",
        "Ramadan",
        "Shawwal",
        "Dhu al-Qi'dah",
        "Dhu al-Hijjah",
      )
    val monthsAr =
      listOf(
        "محرم",
        "صفر",
        "ربيع الأول",
        "ربيع الآخر",
        "جمادى الأولى",
        "جمادى الآخرة",
        "رجب",
        "شعبان",
        "رمضان",
        "شوال",
        "ذو القعدة",
        "ذو الحجة",
      )

    val now = Date()
    val gregEn = SimpleDateFormat("EEEE, d MMM yyyy", Locale.ENGLISH).format(now)
    val gregBn = SimpleDateFormat("d MMMM yyyy", Locale("bn", "BD")).format(now)

    return HijriDateInfo(
      day = day,
      monthIndex = monthIdx,
      year = year,
      monthNameBn = monthsBn.getOrElse(monthIdx) { "" },
      monthNameEn = monthsEn.getOrElse(monthIdx) { "" },
      monthNameAr = monthsAr.getOrElse(monthIdx) { "" },
      gregorianLabelBn = toBengaliDigits(gregBn),
      gregorianLabelEn = gregEn,
      isRamadan = monthIdx == 8,
    )
  }

  fun localTimeZoneHours(): Double {
    val tz = TimeZone.getDefault()
    return tz.getOffset(System.currentTimeMillis()) / 3600000.0
  }

  private fun formatHours(hoursInput: Double): String {
    val hNorm = fixHour(hoursInput + 0.5 / 60.0)
    val hour24 = floor(hNorm).toInt()
    val minute = floor((hNorm - hour24) * 60.0).toInt()
    val amPm = if (hour24 >= 12) "PM" else "AM"
    val hour12 = when {
      hour24 == 0 -> 12
      hour24 > 12 -> hour24 - 12
      else -> hour24
    }
    return String.format(Locale.US, "%d:%02d %s", hour12, minute, amPm)
  }

  private fun julianDate(year: Int, month: Int, day: Int): Double {
    var y = year
    var m = month
    if (m <= 2) {
      y -= 1
      m += 12
    }
    val a = floor(y / 100.0)
    val b = 2 - a + floor(a / 4.0)
    return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
  }

  private fun sunAngleTime(angle: Double, lat: Double, decl: Double): Double {
    val term = (-dsin(angle) - dsin(lat) * dsin(decl)) / (dcos(lat) * dcos(decl))
    val clamped = term.coerceIn(-1.0, 1.0)
    return darccos(clamped) / 15.0
  }

  private fun asrAngleTime(factor: Double, lat: Double, decl: Double): Double {
    val angle = -darccot(factor + dtan(kotlin.math.abs(lat - decl)))
    return sunAngleTime(angle, lat, decl)
  }

  private fun dsin(d: Double) = sin(d * PI / 180.0)
  private fun dcos(d: Double) = cos(d * PI / 180.0)
  private fun dtan(d: Double) = tan(d * PI / 180.0)
  private fun darcsin(x: Double) = asin(x.coerceIn(-1.0, 1.0)) * 180.0 / PI
  private fun darccos(x: Double) = acos(x.coerceIn(-1.0, 1.0)) * 180.0 / PI
  private fun darctan2(y: Double, x: Double) = atan2(y, x) * 180.0 / PI
  private fun darccot(x: Double) = atan(1.0 / x) * 180.0 / PI
  private fun fixAngle(a: Double): Double = a - 360.0 * floor(a / 360.0)
  private fun fixHour(a: Double): Double = a - 24.0 * floor(a / 24.0)
}
