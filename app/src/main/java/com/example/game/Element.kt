package com.example.game

data class Element(
    val symbol: String,
    val name: String,
    val r: Int,
    val g: Int,
    val b: Int,
    val isLightText: Boolean
) {
    val colorHex: String get() = String.format("#%02X%02X%02X", r, g, b)
}

object ElementRegistry {
    val startingElements = listOf(
        Element("H", "Hidrogen", 100, 160, 255, true),
        Element("O", "Oksigen", 255, 80, 80, true),
        Element("C", "Karbon", 80, 80, 80, true),
        Element("N", "Azot", 100, 120, 200, true),
        Element("S", "Kükürd", 200, 200, 60, false),
        Element("P", "Fosfor", 255, 160, 100, false),
        Element("Na", "Sodyum", 255, 200, 60, false),
        Element("Cl", "Xlor", 120, 220, 80, false),
        Element("Fe", "Dəmir", 160, 100, 60, true),
        Element("Ca", "Kalsiyum", 180, 160, 120, false),
        Element("Mg", "Maknezyum", 200, 220, 220, false),
        Element("K", "Kalium", 200, 180, 220, false),
        Element("Al", "Alüminyum", 200, 200, 220, false),
        Element("Cu", "Mis", 200, 140, 60, false),
        Element("Zn", "Çinko", 180, 190, 200, false)
    )

    val discoverableElements = listOf(
        Element("H2O", "Su", 60, 150, 255, true),
        Element("CO2", "Karbon Qazı", 120, 120, 120, true),
        Element("NaCl", "Duz", 240, 240, 200, false),
        Element("Fe2O3", "Pas (Oksid)", 200, 80, 40, true),
        Element("CH4", "Metan", 160, 220, 160, false),
        Element("CO", "Karbon Monoksid", 180, 180, 80, false),
        Element("NaOH", "Soda", 255, 160, 200, false),
        Element("HCl", "Xlorid Turşusu", 200, 255, 120, false),
        Element("H2O2", "Peroksid", 160, 200, 255, false),
        Element("FeO", "Dəmir(II) Oksid", 140, 70, 40, true),
        Element("NO", "Azot Monoksid", 160, 180, 220, false),
        Element("NH3", "Ammonyak", 140, 200, 140, false),
        Element("SO2", "Kükürd Qazı", 200, 200, 100, false),
        Element("H2S", "Kükürd Suyu", 220, 200, 80, false),
        Element("CaO", "Sönməmiş Kirec", 200, 190, 170, false),
        Element("CaCl2", "Kalsiyum Klorür", 190, 180, 200, false),
        Element("CaCO3", "Kalsiyum Karbonat", 230, 220, 200, false),
        Element("Ca(OH)2", "Sönmüş Kirec", 220, 210, 190, false),
        Element("FeS", "Dəmir Sülfür", 120, 100, 60, true),
        Element("FeCl3", "Dəmir Xlorid", 180, 100, 60, true),
        Element("Fe3CPolad", "Polad", 100, 80, 80, true), // Note: user specified "Fe3CPolad Polad" in the table or Fe3C symbol. Let's make the symbol "Fe3C" and name "Polad"
        Element("H2CO3", "Karbon Turşusu", 160, 200, 200, false),
        Element("NH4OH", "Ammonyak Suyu", 160, 220, 180, false),
        Element("H2SO4", "Sülfat Turşusu", 200, 200, 80, false),
        Element("HNO3", "Azot Turşusu", 180, 200, 100, false),
        Element("Na2CO3", "Sodyum Karbonat", 220, 220, 180, false),
        Element("NaHCO3", "Sodyum Bikarbonat", 230, 230, 200, false),
        Element("NaNO3", "Sodyum Nitrat", 210, 210, 180, false),
        Element("NaClO", "Ağardıcı", 200, 255, 200, false),
        Element("P2O5", "Fosfor Oksid", 255, 200, 150, false),
        Element("H3PO4", "Fosfor Turşusu", 200, 180, 160, false),
        Element("Ca3(PO4)2", "Kalsiyum Fosfat", 210, 200, 180, false),
        Element("MgO", "Maqnezium Oksid", 220, 230, 230, false),
        Element("KOH", "Kalium Hidroksid", 210, 190, 230, false),
        Element("Al2O3", "Alüminium Oksid", 210, 210, 230, false),
        Element("CuO", "Mis Oksid", 120, 60, 40, true),
        Element("ZnO", "Sink Oksid", 200, 200, 190, false),
        Element("KCl", "Kalium Xlorid", 220, 200, 220, false),
        Element("MgCl2", "Maqnezium Xlorid", 200, 220, 220, false),
        Element("AlCl3", "Alüminium Xlorid", 200, 200, 215, false),
        Element("CuCl2", "Mis Xlorid", 140, 180, 120, false),
        Element("ZnCl2", "Sink Xlorid", 200, 200, 200, false)
    )

    // Adjusting Fe3C symbol from Fe3CPolad to Fe3C
    val allElements = (startingElements + discoverableElements).map {
        if (it.symbol == "Fe3CPolad") it.copy(symbol = "Fe3C") else it
    }

    val elementMap = allElements.associateBy { it.symbol }

    fun getElement(symbol: String): Element? = elementMap[symbol]

    // 61 reaction recipes
    val reactions: Map<Set<String>, String> = mapOf(
        setOf("H", "O") to "H2O",
        setOf("C", "O") to "CO2",
        setOf("Na", "Cl") to "NaCl",
        setOf("Fe", "O") to "Fe2O3",
        setOf("C", "H") to "CH4",
        setOf("Na", "O") to "NaOH",
        setOf("H", "Cl") to "HCl",
        setOf("H", "H2O") to "H2O2",
        setOf("Fe", "H2O") to "FeO",
        setOf("CO2", "H2O") to "H2CO3",
        setOf("H2O", "C") to "CO",
        setOf("CO", "O") to "CO2",
        setOf("N", "O") to "NO",
        setOf("N", "H") to "NH3",
        setOf("S", "O") to "SO2",
        setOf("S", "H") to "H2S",
        setOf("P", "O") to "P2O5",
        setOf("Fe", "C") to "Fe3C",
        setOf("Fe", "Cl") to "FeCl3",
        setOf("Fe", "S") to "FeS",
        setOf("Ca", "O") to "CaO",
        setOf("Ca", "Cl") to "CaCl2",
        setOf("Ca", "H2O") to "Ca(OH)2",
        setOf("Ca", "CO2") to "CaCO3",
        setOf("Na", "H2O") to "NaOH",
        setOf("H2O", "O") to "H2O2",
        setOf("NH3", "H2O") to "NH4OH",
        setOf("SO2", "H2O") to "H2SO4",
        setOf("NO", "H2O") to "HNO3",
        setOf("CaO", "H2O") to "Ca(OH)2",
        setOf("CO2", "CaO") to "CaCO3",
        setOf("CO2", "NaOH") to "Na2CO3",
        setOf("Cl", "NaOH") to "NaClO",
        setOf("NaOH", "HNO3") to "NaNO3",
        setOf("Na2CO3", "H2O") to "NaHCO3",
        setOf("HCl", "NaOH") to "NaCl",
        setOf("Ca(OH)2", "CO2") to "CaCO3",
        setOf("P2O5", "H2O") to "H3PO4",
        setOf("Ca", "P2O5") to "Ca3(PO4)2",
        setOf("CaO", "P2O5") to "Ca3(PO4)2",
        setOf("Ca(OH)2", "H3PO4") to "Ca3(PO4)2",
        setOf("Mg", "O") to "MgO",
        setOf("K", "O") to "KOH",
        setOf("K", "H2O") to "KOH",
        setOf("Al", "O") to "Al2O3",
        setOf("Cu", "O") to "CuO",
        setOf("Zn", "O") to "ZnO",
        setOf("K", "Cl") to "KCl",
        setOf("Mg", "Cl") to "MgCl2",
        setOf("Al", "Cl") to "AlCl3",
        setOf("Cu", "Cl") to "CuCl2",
        setOf("Zn", "Cl") to "ZnCl2",
        setOf("Al", "Fe2O3") to "Al2O3",
        setOf("CaCl2", "Na2CO3") to "CaCO3",
        setOf("Ca(OH)2", "Na2CO3") to "CaCO3",
        setOf("FeCl3", "NaOH") to "NaCl",
        setOf("MgCl2", "NaOH") to "NaCl",
        setOf("AlCl3", "NaOH") to "NaCl",
        setOf("CuCl2", "NaOH") to "NaCl",
        setOf("ZnCl2", "NaOH") to "NaCl",
        setOf("Fe3C", "H2O") to "CH4"
    )
}
