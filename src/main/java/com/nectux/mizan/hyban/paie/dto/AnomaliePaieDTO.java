package com.nectux.mizan.hyban.paie.dto;

import java.math.BigDecimal;
import java.util.List;

public class AnomaliePaieDTO {
    private Integer effectifTotal;
    private Integer effectifConforme;
    private Integer effectifNetNegatif;
    private Integer effectifEcartPositif;

    private DetailNetNegatifDTO detailNetNegatif;
    private DetailEcartPositifDTO detailEcartPositif;

    private List<AgentAnomalieDTO> agentsAnomalies;

    public static class DetailNetNegatifDTO {
        private Integer casJoursPresence;
        private Integer casAvances;
        private Integer casPrets;

        public Integer getCasJoursPresence() { return casJoursPresence; }
        public void setCasJoursPresence(Integer casJoursPresence) { this.casJoursPresence = casJoursPresence; }

        public Integer getCasAvances() { return casAvances; }
        public void setCasAvances(Integer casAvances) { this.casAvances = casAvances; }

        public Integer getCasPrets() { return casPrets; }
        public void setCasPrets(Integer casPrets) { this.casPrets = casPrets; }
    }

    public static class DetailEcartPositifDTO {
        private Integer casMontant;
        private BigDecimal montantTotal;
        private Integer casRegularisation;

        public Integer getCasMontant() { return casMontant; }
        public void setCasMontant(Integer casMontant) { this.casMontant = casMontant; }

        public BigDecimal getMontantTotal() { return montantTotal; }
        public void setMontantTotal(BigDecimal montantTotal) { this.montantTotal = montantTotal; }

        public Integer getCasRegularisation() { return casRegularisation; }
        public void setCasRegularisation(Integer casRegularisation) { this.casRegularisation = casRegularisation; }
    }

    public static class AgentAnomalieDTO {
        private String matricule;
        private String nomPrenom;
        private String typeAnomalie; // "NET_NEGATIF", "ECART_POSITIF"
        private String cause; // "JOURS_PRESENCE", "AVANCE", "PRET", "MONTANT", "REGULARISATION"
        private BigDecimal montant;
        private BigDecimal netAPayer;
        private Integer joursPresence;

        public String getMatricule() { return matricule; }
        public void setMatricule(String matricule) { this.matricule = matricule; }

        public String getNomPrenom() { return nomPrenom; }
        public void setNomPrenom(String nomPrenom) { this.nomPrenom = nomPrenom; }

        public String getTypeAnomalie() { return typeAnomalie; }
        public void setTypeAnomalie(String typeAnomalie) { this.typeAnomalie = typeAnomalie; }

        public String getCause() { return cause; }
        public void setCause(String cause) { this.cause = cause; }

        public BigDecimal getMontant() { return montant; }
        public void setMontant(BigDecimal montant) { this.montant = montant; }

        public BigDecimal getNetAPayer() { return netAPayer; }
        public void setNetAPayer(BigDecimal netAPayer) { this.netAPayer = netAPayer; }

        public Integer getJoursPresence() { return joursPresence; }
        public void setJoursPresence(Integer joursPresence) { this.joursPresence = joursPresence; }
    }

    // Getters et Setters
    public Integer getEffectifTotal() { return effectifTotal; }
    public void setEffectifTotal(Integer effectifTotal) { this.effectifTotal = effectifTotal; }

    public Integer getEffectifConforme() { return effectifConforme; }
    public void setEffectifConforme(Integer effectifConforme) { this.effectifConforme = effectifConforme; }

    public Integer getEffectifNetNegatif() { return effectifNetNegatif; }
    public void setEffectifNetNegatif(Integer effectifNetNegatif) { this.effectifNetNegatif = effectifNetNegatif; }

    public Integer getEffectifEcartPositif() { return effectifEcartPositif; }
    public void setEffectifEcartPositif(Integer effectifEcartPositif) { this.effectifEcartPositif = effectifEcartPositif; }

    public DetailNetNegatifDTO getDetailNetNegatif() { return detailNetNegatif; }
    public void setDetailNetNegatif(DetailNetNegatifDTO detailNetNegatif) { this.detailNetNegatif = detailNetNegatif; }

    public DetailEcartPositifDTO getDetailEcartPositif() { return detailEcartPositif; }
    public void setDetailEcartPositif(DetailEcartPositifDTO detailEcartPositif) { this.detailEcartPositif = detailEcartPositif; }

    public List<AgentAnomalieDTO> getAgentsAnomalies() { return agentsAnomalies; }
    public void setAgentsAnomalies(List<AgentAnomalieDTO> agentsAnomalies) { this.agentsAnomalies = agentsAnomalies; }
}
