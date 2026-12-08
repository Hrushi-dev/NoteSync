package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Futuristic Deep Space Dark Palette (matching the 4-screen NoteSync reference)
val SlateAbyss = Color(0xFF05060D)          // Near-black deep cosmos background
val SlateSurface = Color(0xFF0C0E1C)        // Subtle dark glass card surface
val SlateSurfaceHigh = Color(0xFF13172B)    // Elevated glass container / pill track
val SlateOutline = Color(0xFF232946)        // Subtle luminous glass border
val SlateOutlineVariant = Color(0xFF181C32) // Soft hairline divider

// Electric Violet & Luminous Cyan Accents
val ElectricIndigo = Color(0xFF8B5CF6)      // Electric violet primary accent
val ElectricIndigoLight = Color(0xFFA78BFA) // Soft violet highlight
val ElectricVioletDeep = Color(0xFF6D28D9)  // Deep violet gradient stop
val OrbPurple = Color(0xFF9C43FE)           // React Bits Orb primary swirl color
val OrbCyan = Color(0xFF4CC2E9)             // React Bits Orb secondary swirl color
val OrbDeepBlue = Color(0xFF101499)         // React Bits Orb deep glow color
val LuminousCyan = Color(0xFF38BDF8)        // Electric cyan accent

// Typography & Semantic Accents
val ChalkWhite = Color(0xFFF8FAFC)          // Crisp alabaster white
val MutedSlate = Color(0xFF94A3B8)          // Cool muted slate for subtitles
val WarmAmber = Color(0xFFF59E0B)           // Amber highlight for idea bulb / warnings
val EmeraldSuccess = Color(0xFF10B981)      // Emerald green for AI Cleanup ON & Detected badges
val RoseError = Color(0xFFF43F5E)           // Vibrant crimson for recording dot & Finish button

// Signature Gradients from the Visual Reference
val CyanToVioletGradient = Brush.horizontalGradient(
    colors = listOf(
        Color(0xFF38BDF8),
        Color(0xFF6366F1),
        Color(0xFF9C43FE)
    )
)

val VioletToCyanGradient = Brush.horizontalGradient(
    colors = listOf(
        Color(0xFF8B5CF6),
        Color(0xFF6366F1),
        Color(0xFF38BDF8)
    )
)

val RecordBannerGradient = Brush.horizontalGradient(
    colors = listOf(
        Color(0xFF9333EA),
        Color(0xFF6366F1),
        Color(0xFF3B82F6)
    )
)

val SubjectPaletteHexes = listOf(
    "#8B5CF6", // Electric Violet
    "#38BDF8", // Luminous Cyan
    "#6366F1", // Indigo
    "#10B981", // Emerald
    "#F59E0B", // Amber
    "#EC4899", // Magenta
)

val MindMapBranchColors = listOf(
    ElectricIndigo,
    LuminousCyan,
    OrbPurple,
    EmeraldSuccess,
    WarmAmber,
    ElectricIndigoLight
)
