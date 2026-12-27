package com.nectux.mizan.hyban.paie.service.impl;



import java.io.FileOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.Year;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

import com.nectux.mizan.hyban.paie.dto.*;
import com.nectux.mizan.hyban.paie.entity.*;
import com.nectux.mizan.hyban.paie.repository.*;
import com.nectux.mizan.hyban.paie.service.BulletinPaieService;
import com.nectux.mizan.hyban.parametrages.entity.Rubrique;
import com.nectux.mizan.hyban.parametrages.entity.Societe;
import com.nectux.mizan.hyban.parametrages.repository.PlanningCongeRepository;
import com.nectux.mizan.hyban.parametrages.service.RubriqueService;
import com.nectux.mizan.hyban.parametrages.service.SocieteService;
import com.nectux.mizan.hyban.personnel.specifque.entity.Employee;
import com.nectux.mizan.hyban.personnel.specifque.entity.SpecialContract;
import com.nectux.mizan.hyban.personnel.specifque.repository.EmployeeRepository;
import com.nectux.mizan.hyban.personnel.specifque.repository.SpecialContractRepository;
import com.nectux.mizan.hyban.utils.DifferenceDate;
import com.nectux.mizan.hyban.parametrages.entity.PeriodePaie;
import com.nectux.mizan.hyban.parametrages.entity.PlanningConge;
import com.nectux.mizan.hyban.parametrages.repository.PeriodePaieRepository;
import com.nectux.mizan.hyban.personnel.entity.ContratPersonnel;
import com.nectux.mizan.hyban.personnel.entity.Personnel;
import com.nectux.mizan.hyban.personnel.repository.ContratPersonnelRepository;
import com.nectux.mizan.hyban.personnel.repository.PersonnelRepository;
//import com.nectux.mizan.hyban.utils.GenericSpecifications;
import com.nectux.mizan.hyban.utils.Erreur;
import com.nectux.mizan.hyban.utils.PrintLs;
import com.nectux.mizan.hyban.utils.ProvisionConge;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.PersistenceContext;

@Transactional
@Service("bulletinPaieService")
public class BulletinPaieServiceImpl implements BulletinPaieService {

    private static final Logger logger = LogManager.getLogger(BulletinPaieServiceImpl.class);

    @Autowired private EchelonnementRepository echelonnementRepository;
    @Autowired private BulletinPaieRepository bulletinPaieRepository;
    @Autowired private BulletinSpecialeRepository bulletinSpecialeRepository;
    @Autowired private PrimePersonnelRepository primePersonnelRepository;
    @Autowired private RubriqueService rubriqueService;
    //@Autowired private LivreDePaieRepository livreDePaieRepository;
    @Autowired private PeriodePaieRepository periodePaieRepository;
    @Autowired private PersonnelRepository personnelRepository;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private ContratPersonnelRepository contratPersonnelRepository;
    @Autowired private SpecialContractRepository specialContractRepository;
    @Autowired private SocieteService societeService;
    @Autowired private TempEffectifRepository tempeffectifRepository;
    @Autowired private PlanningCongeRepository planningCongeRepository;
    @Autowired private com.nectux.mizan.hyban.personnel.service.CategorieService categorieService;

    @PersistenceContext private EntityManager entityManager;

    List<LivreDePaie> livredepaieList=null;
    List<LivreDePaieSpeciale> livreDePaieSpeciales=null;
    List<LivreDePaieV2> livredepaieListV2=null;
    List<BulletinPaie> bulletinpaieList;

    @Override
    public RapportBullDTO buildBulletinData(Long idCV) {
        BulletinPaie bulletin=new BulletinPaie();
        RapportBullDTO rapportBullDTO=new RapportBullDTO();

        try {
            bulletin = bulletinPaieRepository.findById(idCV).orElseThrow(() -> new EntityNotFoundException("Pret not found for id " + idCV));;

            List<ImprimBulletinPaie> listImprimBulletinPaie = new ArrayList<ImprimBulletinPaie>();
            List<ImprimBulletinPaie> listImprimBulletinPaieEngt = new ArrayList<ImprimBulletinPaie>();
            List<ImprimBulletinPaie> listImprimBulletinPaieIndem = new ArrayList<ImprimBulletinPaie>();

            if(bulletin.getId() != null) {


                ImprimBulletinPaie imprimBulletinPaieSB = new ImprimBulletinPaie();
                imprimBulletinPaieSB.setLibelle("SALAIRE DE BASE CATEGORIEL");
                imprimBulletinPaieSB.setTaux(bulletin.getJourTravail());
                //calcul de la base
                //	if(bulletin.getJourTravail() == 30){
                imprimBulletinPaieSB.setBase(bulletin.getSalairbase());
                imprimBulletinPaieSB.setGain(bulletin.getSalairbase());
                listImprimBulletinPaie.add(imprimBulletinPaieSB);

                ImprimBulletinPaie imprimBulletinPaieSs = new ImprimBulletinPaie();
                imprimBulletinPaieSs.setLibelle("SURSALAIRE");
                imprimBulletinPaieSs.setTaux(bulletin.getJourTravail());
                imprimBulletinPaieSs.setBase(bulletin.getSursalaire());
                imprimBulletinPaieSs.setGain(bulletin.getSursalaire());
                listImprimBulletinPaie.add(imprimBulletinPaieSs);


                ImprimBulletinPaie imprimBulletinPaieanc = new ImprimBulletinPaie();
                imprimBulletinPaieanc.setLibelle("PRIME D'ANCIENNETE");
                imprimBulletinPaieanc.setBase(bulletin.getPrimeanciennete());
                imprimBulletinPaieanc.setGain(bulletin.getPrimeanciennete());
                listImprimBulletinPaie.add(imprimBulletinPaieanc);

                ImprimBulletinPaie imprimBulletinPaiePanc = new ImprimBulletinPaie();
                imprimBulletinPaiePanc.setLibelle("INDEMNITE DE RESIDENCE");
                imprimBulletinPaiePanc.setTaux(bulletin.getJourTravail());

                imprimBulletinPaiePanc.setBase(bulletin.getIndemnitelogement());
                imprimBulletinPaiePanc.setGain(bulletin.getIndemnitelogement());
                listImprimBulletinPaie.add(imprimBulletinPaiePanc);

                ImprimBulletinPaie imprimBulletinPaieLog = new ImprimBulletinPaie();
                imprimBulletinPaieLog.setLibelle("IND. DE TRANSPORT IMP ");
                imprimBulletinPaieLog.setTaux(bulletin.getJourTravail());
                //calcul de la base
                //	if(bulletin.getJourTravail() == 30){
                imprimBulletinPaieLog.setBase(bulletin.getIndemniteTransportImp());
                imprimBulletinPaieLog.setGain(bulletin.getIndemniteTransportImp());
                listImprimBulletinPaie.add(imprimBulletinPaieLog);

                ImprimBulletinPaie imprimBulletinPaieDivImp1 = new ImprimBulletinPaie();
                imprimBulletinPaieDivImp1.setLibelle("PRIMES IMPOSABLES ");
                imprimBulletinPaieDivImp1.setTaux(bulletin.getJourTravail());
                //calcul de la base
                //	if(bulletin.getJourTravail() == 30){
                imprimBulletinPaieDivImp1.setBase(bulletin.getAutreIndemImposable());
                imprimBulletinPaieDivImp1.setGain(bulletin.getAutreIndemImposable());
                listImprimBulletinPaie.add(imprimBulletinPaieDivImp1);

                List<Rubrique> listPrimeImp = new ArrayList<Rubrique>();
                listPrimeImp = rubriqueService.getRubriquesActivesType(1);
                for (Rubrique rubrique : listPrimeImp) {
                    List<PrimePersonnel> listprimepersonnel = new ArrayList<PrimePersonnel>();
                    listprimepersonnel = primePersonnelRepository.findByContratPersonnelIdAndPeriodePaieIdAndPrimeId(bulletin.getContratPersonnel().getId(), bulletin.getPeriodePaie().getId(), rubrique.getId());
                    if (listprimepersonnel.size() > 0 && listprimepersonnel.get(0) != null) {
                        ImprimBulletinPaie imprimBulletinPaieDivImp = new ImprimBulletinPaie();
                        imprimBulletinPaieDivImp.setLibelle(listprimepersonnel.get(0).getPrime().getLibelle());
                        if (listprimepersonnel.get(0).getPrime().getTaux() != null)
                            imprimBulletinPaieDivImp.setTaux(BigDecimal.valueOf(listprimepersonnel.get(0).getValeur()));
                        else
                            imprimBulletinPaieDivImp.setTaux(bulletin.getJourTravail());
                        imprimBulletinPaieDivImp.setBase(listprimepersonnel.get(0).getMontant());
                        imprimBulletinPaieDivImp.setGain(listprimepersonnel.get(0).getMontant());
                        listImprimBulletinPaie.add(imprimBulletinPaieDivImp);
                    }
                }
                List<Rubrique> listPrimeImp1 = new ArrayList<Rubrique>();
                listPrimeImp1 = rubriqueService.getRubriquesActivesType(3);
                for (Rubrique rubrique : listPrimeImp1) {
                    List<PrimePersonnel> listprimepersonnel1 = new ArrayList<PrimePersonnel>();
                    listprimepersonnel1 = primePersonnelRepository.findByContratPersonnelIdAndPeriodePaieIdAndPrimeId(bulletin.getContratPersonnel().getId(), bulletin.getPeriodePaie().getId(), rubrique.getId());
                    if (listprimepersonnel1.size() > 0 && listprimepersonnel1.get(0) != null) {
                        ImprimBulletinPaie imprimBulletinPaieDivImp10 = new ImprimBulletinPaie();
                        imprimBulletinPaieDivImp10.setLibelle(listprimepersonnel1.get(0).getPrime().getLibelle());
                        imprimBulletinPaieDivImp10.setTaux(bulletin.getJourTravail());
                        imprimBulletinPaieDivImp10.setBase(listprimepersonnel1.get(0).getMontant().subtract(listprimepersonnel1.get(0).getPrime().getMtExedent()));
                        imprimBulletinPaieDivImp10.setGain(listprimepersonnel1.get(0).getMontant().subtract(listprimepersonnel1.get(0).getPrime().getMtExedent()));
                        listImprimBulletinPaie.add(imprimBulletinPaieDivImp10);
                    }
                }

                ImprimBulletinPaie imprimBulletinPaieBrutImpos = new ImprimBulletinPaie();
                imprimBulletinPaieBrutImpos.setLibelle("***** Salaire Brut Imposable ******");
                imprimBulletinPaieBrutImpos.setGain(bulletin.getBrutImposable());
                listImprimBulletinPaie.add(imprimBulletinPaieBrutImpos);

                ImprimBulletinPaie imprimBulletinPaieTransport = new ImprimBulletinPaie();
                imprimBulletinPaieTransport.setLibelle("IND. DE TRANSPORT NON IMPOS");
                //imprimBulletinPaieTransport.setTaux(bulletin.getJourTravail());
                imprimBulletinPaieTransport.setGain(bulletin.getIndemniteTransport());
                listImprimBulletinPaie.add(imprimBulletinPaieTransport);

//			ImprimBulletinPaie imprimBulletinPaieRESP= new ImprimBulletinPaie();
//			imprimBulletinPaieRESP.setLibelle("AUTRES NON IMPOSABLES ");
//			//imprimBulletinPaieRESP.setTaux(bulletin.getJourTravail());
//			imprimBulletinPaieRESP.setGain(bulletin.getAutreNonImposable());
//			listImprimBulletinPaie.add(imprimBulletinPaieRESP);

                List<Rubrique> listPrimeImpnon = new ArrayList<Rubrique>();
                listPrimeImpnon = rubriqueService.getRubriquesActivesType(2);
                for (Rubrique rubrique : listPrimeImpnon) {
                    List<PrimePersonnel> listprimepersonnel = new ArrayList<PrimePersonnel>();
                    listprimepersonnel = primePersonnelRepository.findByContratPersonnelIdAndPeriodePaieIdAndPrimeId(bulletin.getContratPersonnel().getId(), bulletin.getPeriodePaie().getId(), rubrique.getId());
                    if (listprimepersonnel.size() > 0 && listprimepersonnel.get(0) != null) {
                        ImprimBulletinPaie imprimBulletinPaieDivImp = new ImprimBulletinPaie();
                        imprimBulletinPaieDivImp.setLibelle(listprimepersonnel.get(0).getPrime().getLibelle());
                        imprimBulletinPaieDivImp.setTaux(bulletin.getJourTravail());
                        imprimBulletinPaieDivImp.setBase(listprimepersonnel.get(0).getMontant());
                        imprimBulletinPaieDivImp.setGain(listprimepersonnel.get(0).getMontant());
                        listImprimBulletinPaie.add(imprimBulletinPaieDivImp);
                    }
                }
                List<Rubrique> listPrimeImp12 = new ArrayList<Rubrique>();
                listPrimeImp12 = rubriqueService.getRubriquesActivesType(3);
                for (Rubrique rubrique : listPrimeImp12) {
                    List<PrimePersonnel> listprimepersonnel1 = new ArrayList<PrimePersonnel>();
                    listprimepersonnel1 = primePersonnelRepository.findByContratPersonnelIdAndPeriodePaieIdAndPrimeId(bulletin.getContratPersonnel().getId(), bulletin.getPeriodePaie().getId(), rubrique.getId());
                    if (listprimepersonnel1.size() > 0 && listprimepersonnel1.get(0) != null) {
                        ImprimBulletinPaie imprimBulletinPaieDivImp10 = new ImprimBulletinPaie();
                        imprimBulletinPaieDivImp10.setLibelle(listprimepersonnel1.get(0).getPrime().getLibelle());
                        imprimBulletinPaieDivImp10.setTaux(bulletin.getJourTravail());
                        imprimBulletinPaieDivImp10.setBase(listprimepersonnel1.get(0).getMontant().subtract(listprimepersonnel1.get(0).getPrime().getMtExedent()));
                        imprimBulletinPaieDivImp10.setGain(listprimepersonnel1.get(0).getMontant().subtract(listprimepersonnel1.get(0).getPrime().getMtExedent())  );
                        listImprimBulletinPaie.add(imprimBulletinPaieDivImp10);
                    }
                }

                ImprimBulletinPaie imprimBulletinPaieSalBrutNon = new ImprimBulletinPaie();
                imprimBulletinPaieSalBrutNon.setLibelle("***** Salaire Brut Non Imposable ******");
                imprimBulletinPaieSalBrutNon.setTaux(bulletin.getJourTravail());
                imprimBulletinPaieSalBrutNon.setGain(bulletin.getBrutNonImposable());
                listImprimBulletinPaie.add(imprimBulletinPaieSalBrutNon);

                List<Rubrique> listPrimeG = new ArrayList<Rubrique>();
                listPrimeG = rubriqueService.getRubriquesActivesType(5);
                for (Rubrique rubrique : listPrimeG) {
                    List<PrimePersonnel> listprimepersonnel = new ArrayList<PrimePersonnel>();
                    listprimepersonnel = primePersonnelRepository.findByContratPersonnelIdAndPeriodePaieIdAndPrimeId(bulletin.getContratPersonnel().getId(), bulletin.getPeriodePaie().getId(), rubrique.getId());
                    if (listprimepersonnel.size() > 0 && listprimepersonnel.get(0) != null) {
                        ImprimBulletinPaie imprimBulletinPaieDivImp = new ImprimBulletinPaie();
                        imprimBulletinPaieDivImp.setLibelle(listprimepersonnel.get(0).getPrime().getLibelle());
                        //imprimBulletinPaieDivImp.setTaux(null);
                        imprimBulletinPaieDivImp.setBase(listprimepersonnel.get(0).getMontant());
                        imprimBulletinPaieDivImp.setGain(listprimepersonnel.get(0).getMontant());
                        listImprimBulletinPaie.add(imprimBulletinPaieDivImp);
                    }
                }


                ImprimBulletinPaie imprimBulletinPaieIts = new ImprimBulletinPaie();
                imprimBulletinPaieIts.setLibelle("I.T.S (nouveau Barême)");
                imprimBulletinPaieIts.setTaux(null);
                imprimBulletinPaieIts.setBase(bulletin.getBrutImposable());
                imprimBulletinPaieIts.setRetenue(bulletin.getIts());
                listImprimBulletinPaie.add(imprimBulletinPaieIts);

                ImprimBulletinPaie imprimBulletinPaieCMU = new ImprimBulletinPaie();
                imprimBulletinPaieCMU.setLibelle("CMU Salarial");
                imprimBulletinPaieCMU.setRetenue(bulletin.getCMUSalarial());
                listImprimBulletinPaie.add(imprimBulletinPaieCMU);




                ImprimBulletinPaie imprimBulletinPaieCnps = new ImprimBulletinPaie();
                imprimBulletinPaieCnps.setLibelle("RETRAITE CNPS ");
                imprimBulletinPaieCnps.setTaux(BigDecimal.valueOf(6.30));
                imprimBulletinPaieCnps.setBase(bulletin.getBasecnps());
                imprimBulletinPaieCnps.setRetenue(bulletin.getCnps());
                listImprimBulletinPaie.add(imprimBulletinPaieCnps);

                ImprimBulletinPaie imprimBulletinPaieIS = new ImprimBulletinPaie();
                imprimBulletinPaieIS.setLibelle("IMPOTS/SALAIRE LOCAL");
                //imprimBulletinPaieCn.setTaux(1.2D);
                //imprimBulletinPaieCn.setBase(bulletin.getBrutImposable());
                imprimBulletinPaieIS.setRetenuePatron(bulletin.getIsPatronal());
                listImprimBulletinPaie.add(imprimBulletinPaieIS);

                ImprimBulletinPaie imprimBulletinPaieCMUPATR = new ImprimBulletinPaie();
                imprimBulletinPaieCMUPATR.setLibelle("CMU Patronal");
                //imprimBulletinPaieCn.setTaux(1.2D);
                //imprimBulletinPaieCn.setBase(bulletin.getBrutImposable());
                imprimBulletinPaieCMUPATR.setRetenuePatron(bulletin.getCMUPatronal());
                listImprimBulletinPaie.add(imprimBulletinPaieCMUPATR);



                ImprimBulletinPaie imprimBulletinPaieCnpsPATRON = new ImprimBulletinPaie();
                imprimBulletinPaieCnpsPATRON.setLibelle("RETRAITE CNPS/PART PATRONAL ");
                //SSSS	imprimBulletinPaieCnpsPATRON.setTauxPatron(7.70);
                imprimBulletinPaieCnpsPATRON.setBase(bulletin.getBasecnps());
                imprimBulletinPaieCnpsPATRON.setRetenuePatron(bulletin.getRetraite());
                listImprimBulletinPaie.add(imprimBulletinPaieCnpsPATRON);


                ImprimBulletinPaie imprimBulletinPaiePF = new ImprimBulletinPaie();
                imprimBulletinPaiePF.setLibelle("PRESTATION FAMILIALE");
                //imprimBulletinPaiePF.setTauxPatron(5.75);
                imprimBulletinPaiePF.setBase(BigDecimal.valueOf(70000));
                imprimBulletinPaiePF.setRetenuePatron(bulletin.getPrestationFamiliale());
                listImprimBulletinPaie.add(imprimBulletinPaiePF);

                ImprimBulletinPaie imprimBulletinPaieAC = new ImprimBulletinPaie();
                imprimBulletinPaieAC.setLibelle("ACCIDENT DE TRAVAIL");
                imprimBulletinPaieAC.setTauxPatron(BigDecimal.valueOf(2.0));
                imprimBulletinPaieAC.setBase(BigDecimal.valueOf(70000));
                imprimBulletinPaieAC.setRetenuePatron(bulletin.getAccidentTravail());
                listImprimBulletinPaie.add(imprimBulletinPaieAC);

                ImprimBulletinPaie imprimBulletinPaieTA = new ImprimBulletinPaie();
                imprimBulletinPaieTA.setLibelle("FDFP -TAXE APPRENTISAGE ");
                imprimBulletinPaieTA.setTauxPatron(BigDecimal.valueOf(0.40));
                imprimBulletinPaieTA.setBase(bulletin.getBrutImposable());
                imprimBulletinPaieTA.setRetenuePatron(bulletin.getTa());
                listImprimBulletinPaie.add(imprimBulletinPaieTA);

                ImprimBulletinPaie imprimBulletinPaieFDFP = new ImprimBulletinPaie();
                imprimBulletinPaieFDFP.setLibelle("FDFP -TAXE A LA FPC ");
                imprimBulletinPaieFDFP.setTauxPatron(BigDecimal.valueOf(0.6D));
                imprimBulletinPaieFDFP.setBase(bulletin.getBrutImposable());
                imprimBulletinPaieFDFP.setRetenuePatron(bulletin.getFpc());
                listImprimBulletinPaie.add(imprimBulletinPaieFDFP);

                ImprimBulletinPaie imprimBulletinPaieFDFPRegul = new ImprimBulletinPaie();
                imprimBulletinPaieFDFPRegul.setLibelle("FDFP -TAXE A LA FPC  REGUL");
                imprimBulletinPaieFDFPRegul.setTauxPatron(BigDecimal.valueOf(0.6D));
                imprimBulletinPaieFDFPRegul.setBase(bulletin.getBrutImposable());
                imprimBulletinPaieFDFPRegul.setRetenuePatron(bulletin.getFpcregul());
                listImprimBulletinPaie.add(imprimBulletinPaieFDFPRegul);


                ImprimBulletinPaie imprimBulletinPaieAMAO = new ImprimBulletinPaie();
                imprimBulletinPaieAMAO.setLibelle("AVANCES/ACOMPTES ");
                //imprimBulletinPaieCn.setTaux(1.2D);
                //imprimBulletinPaieCn.setBase(bulletin.getBrutImposable());
                imprimBulletinPaieAMAO.setRetenue(bulletin.getAvanceetacompte());
                listImprimBulletinPaie.add(imprimBulletinPaieAMAO);

                ImprimBulletinPaie imprimBulletinPaieAMAO1 = new ImprimBulletinPaie();
                imprimBulletinPaieAMAO1.setLibelle("AUTRES PRETS ");
                imprimBulletinPaieAMAO1.setRetenue(bulletin.getPretaloes());
                listImprimBulletinPaie.add(imprimBulletinPaieAMAO1);
                List<Rubrique> listPrimeM = new ArrayList<Rubrique>();
                listPrimeM = rubriqueService.getRubriquesActivesType(4);
                for (Rubrique rubrique : listPrimeM) {
                    List<PrimePersonnel> listprimepersonnel = new ArrayList<PrimePersonnel>();
                    listprimepersonnel = primePersonnelRepository.findByContratPersonnelIdAndPeriodePaieIdAndPrimeId(bulletin.getContratPersonnel().getId(), bulletin.getPeriodePaie().getId(), rubrique.getId());
                    if (listprimepersonnel.size() > 0 && listprimepersonnel.get(0) != null) {
                        ImprimBulletinPaie imprimBulletinPaieDivImp = new ImprimBulletinPaie();
                        imprimBulletinPaieDivImp.setLibelle(listprimepersonnel.get(0).getPrime().getLibelle());
                        //imprimBulletinPaieDivImp.setTaux(null);
                        //	imprimBulletinPaieDivImp.setBase(listprimepersonnel.get(0).getMontant());
                        imprimBulletinPaieDivImp.setRetenue(listprimepersonnel.get(0).getMontant());
                        listImprimBulletinPaie.add(imprimBulletinPaieDivImp);
                    }
                }


                rapportBullDTO.setImprimBulletinPaies(listImprimBulletinPaie);


                Date dateRetourDernierConge = null;
                if (bulletin.getContratPersonnel().getPersonnel().getDateRetourcge() == null) {
                    logger.info("**********************************************g suiiiiiiiiiiiiii");
                    dateRetourDernierConge = bulletin.getContratPersonnel().getPersonnel().getDateArrivee();
                } else {
                    dateRetourDernierConge = bulletin.getContratPersonnel().getPersonnel().getDateRetourcge();
                }
                int tps = ProvisionConge.calculerTempsPresence(dateRetourDernierConge, bulletin.getPeriodePaie().getDatefin());
                bulletin.setNbcongedu(String.valueOf(bulletin.getTempsOfpresence()));
                bulletin.setTpsdepresence(String.valueOf(bulletin.getMoisOfpresence()));
              //  bulletin.setJourTravail();
               // JRDataSource jrDatasource = null;

              //  ::listImprimebulletin.add(bulletin);
                //System.out.println("-----------nb list bull imprrrr "+listImprimebulletin.size());
                //impressionService.imprimeListBulletinN(codeAnsco, listImprimebulletin, 1);
                List<Societe> malist = societeService.findtsmois();

              //  modelMap.addAttribute("logo", request.getSession().getServletContext().getRealPath(malist.get(0).getUrlLogo()));
               // modelMap.addAttribute("montantcumulSalaireNet", Utils.formattingAmount(bulletin.getCumulSalaireNet()));
            //    modelMap.addAttribute("montantcumulIts", Utils.formattingAmount(bulletin.getCumulIts()));


                //BulletinPaie bulletinData = getPayslipData(bulletin.getId(),bulletin);
               // byte[] pdfBytes = generatePayslipPdf(bulletin,request);

              //  HttpHeaders headers = new HttpHeaders();
               // headers.setContentType(MediaType.APPLICATION_PDF);
              //  headers.setContentDispositionFormData("filename", "Bulletin_Paie.pdf");
                rapportBullDTO.setBulletinPaie(bulletin);
                return rapportBullDTO;
            }
        } catch (Exception e) {
            e.printStackTrace(); // Remplacer par un logger
            //return ResponseEntity.internalServerError().build();
        }
        return null;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BulletinPaie save(BulletinPaie bulletinPaie) {
        // TODO Auto-generated method stub
        bulletinPaie = bulletinPaieRepository.save(bulletinPaie);

        return bulletinPaie;
    }

    private void persistGeneratedBulletins(Long idPeriode, List<LivreDePaie> livreRows) {
        if (idPeriode == null || livreRows == null || livreRows.isEmpty()) {
            return;
        }

        PeriodePaie periodePaie = periodePaieRepository.findById(idPeriode).orElse(null);
        if (periodePaie == null) {
            return;
        }

        List<BulletinPaie> bullList = new ArrayList<BulletinPaie>();
        for (LivreDePaie livre : livreRows) {
            if (livre == null || livre.getBullpaie() == null || livre.getPeriodePaie() == null) {
                continue;
            }
            if (!Objects.equals(livre.getPeriodePaie().getId(), idPeriode)) {
                continue;
            }
            bullList.add(livre.getBullpaie());
        }

        if (bullList.isEmpty()) {
            return;
        }

        bulletinPaieRepository.deleteAll(bulletinPaieRepository.findByPeriodePaie(periodePaie));
        // Flusher les DELETE puis vider le contexte : sinon les entités "removed"
        // restent en session et saveAll() lève NonUniqueObjectException sur les mêmes ids
        entityManager.flush();
        entityManager.clear();
        bulletinPaieRepository.saveAll(bullList);
    }

    /**
     * Persiste les bulletins générés en ne remplaçant QUE ceux des personnels
     * présents dans livreRows (les autres bulletins de la période sont conservés).
     */
    private void persistGeneratedBulletinsSelection(Long idPeriode, List<LivreDePaie> livreRows) {
        if (idPeriode == null || livreRows == null || livreRows.isEmpty()) {
            return;
        }

        PeriodePaie periodePaie = periodePaieRepository.findById(idPeriode).orElse(null);
        if (periodePaie == null) {
            return;
        }

        List<BulletinPaie> bullList = new ArrayList<BulletinPaie>();
        Set<Long> personnelIds = new HashSet<Long>();
        for (LivreDePaie livre : livreRows) {
            if (livre == null || livre.getBullpaie() == null || livre.getPeriodePaie() == null) {
                continue;
            }
            if (!Objects.equals(livre.getPeriodePaie().getId(), idPeriode)) {
                continue;
            }
            bullList.add(livre.getBullpaie());
            if (livre.getContratPersonnel() != null && livre.getContratPersonnel().getPersonnel() != null) {
                personnelIds.add(livre.getContratPersonnel().getPersonnel().getId());
            }
        }

        if (bullList.isEmpty() || personnelIds.isEmpty()) {
            return;
        }

        bulletinPaieRepository.deleteAll(
                bulletinPaieRepository.findByPeriodePaieAndContratPersonnelPersonnelIdIn(periodePaie, personnelIds));
        entityManager.flush();
        entityManager.clear();
        bulletinPaieRepository.saveAll(bullList);
    }


    @Override
    public Boolean delete(Long id) {
        // TODO Auto-generated method stub
        BulletinPaie bulletinPaie = bulletinPaieRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ContratPersonnel not found for id " + id));

        bulletinPaieRepository.delete(bulletinPaie);
        return true;
    }

    @Override
    public int count() {
        // TODO Auto-generated method stub
        return (int) bulletinPaieRepository.count();
    }

    /**
     * Enrichit une liste de bulletins avec leurs listes de primes (PrimePersonnel)
     * classées par etatImposition.  Les champs sont @Transient côté JPA,
     * donc cette méthode doit être appelée après chaque chargement depuis la base.
     */
    private void enrichBulletinsWithPrimeLists(List<BulletinPaie> bulletins, PeriodePaie periode) {
        if (bulletins == null || bulletins.isEmpty() || periode == null) return;

        List<PrimePersonnel> allPrimes = primePersonnelRepository.findByPeriodePaieId(periode.getId());
        Map<Long, List<PrimePersonnel>> primesByContract = allPrimes.stream()
                .filter(p -> p.getContratPersonnel() != null)
                .collect(Collectors.groupingBy(p -> p.getContratPersonnel().getId()));

        for (BulletinPaie bulletin : bulletins) {
            if (bulletin.getContratPersonnel() == null) continue;

            Long contractId = bulletin.getContratPersonnel().getId();
            List<PrimePersonnel> contractPrimes = primesByContract.getOrDefault(contractId, Collections.emptyList());

            List<PrimePersonnel> listIndemniteBrut = new ArrayList<>();
            List<PrimePersonnel> listIndemniteNonImp = new ArrayList<>();
            List<PrimePersonnel> listRetenueMutuelle = new ArrayList<>();
            List<PrimePersonnel> listRetenueSociale = new ArrayList<>();
            List<PrimePersonnel> listGainsNet = new ArrayList<>();

            for (PrimePersonnel pp : contractPrimes) {
                if (pp.getPrime() == null) continue;
                int etat = pp.getPrime().getEtatImposition();
                switch (etat) {
                    case 1 -> listIndemniteBrut.add(pp);
                    case 2 -> listIndemniteNonImp.add(pp);
                    case 3 -> listIndemniteNonImp.add(pp);
                    case 4 -> listRetenueMutuelle.add(pp);
                    case 5 -> listGainsNet.add(pp);
                    case 6 -> listRetenueSociale.add(pp);
                }
            }

            bulletin.setListIndemniteBrut(listIndemniteBrut);
            bulletin.setListIndemniteNonImp(listIndemniteNonImp);
            bulletin.setListRetenueMutuellt(listRetenueMutuelle);
            bulletin.setListRetenueSociale(listRetenueSociale);
            bulletin.setListGainsNet(listGainsNet);
        }
    }

    @Override
    public BulletinPaieDTO loadBulletinPaie(Pageable pageable,PeriodePaie maperiode) {
        // TODO Auto-generated method stub
        BulletinPaieDTO bulletinPaieDTO = new BulletinPaieDTO();
        List<BulletinPaie> firstlist=new ArrayList<BulletinPaie>();

        Page<BulletinPaie> page = bulletinPaieRepository.findByPeriodePaieOrderByContratPersonnelPersonnelNomAsc(pageable,maperiode);
        List<BulletinPaie> bulletins = page.getContent();
        enrichBulletinsWithPrimeLists(bulletins, maperiode);
        bulletinPaieDTO.setRows(bulletins);
        bulletinPaieDTO.setTotal(page.getTotalElements());
        logger.info(new StringBuilder().append(">>>>> UTILISATEURS CHARGES AVEC SUCCES").toString());
        return bulletinPaieDTO;
    }
    public BulletinPaieDTO getCurrentYearBulletins(Long personnelId,String annee) {
        int currentYear = Year.now().getValue();
        BulletinPaieDTO bulletinPaieDTO = new BulletinPaieDTO();
        List<BulletinPaie> bulletins = bulletinPaieRepository
                .findByContratPersonnelPersonnelIdAndPeriodePaieAnneeAnnee(personnelId, annee);
        bulletinPaieDTO.setRows(bulletins);
        bulletinPaieDTO.setTotal(bulletins.size());
        return bulletinPaieDTO ;
    }


    public List<ImprimBulletinPaie> getlistImpData(BulletinPaie bulletin){
        List<ImprimBulletinPaie> listImprimBulletinPaie = new ArrayList<ImprimBulletinPaie>();
        BigDecimal taux = bulletin.getJourTravail();

        listImprimBulletinPaie.add(ajouterImprimBulletinPaie( "SALAIRE DE BASE CATEGORIEL", taux, bulletin.getSalairbase(), bulletin.getSalairbase(),BigDecimal.ZERO,null,null));
        listImprimBulletinPaie.add(ajouterImprimBulletinPaie( "SURSALAIRE", taux, bulletin.getSursalaire(), bulletin.getSursalaire(),BigDecimal.ZERO,null,null));
        listImprimBulletinPaie.add(ajouterImprimBulletinPaie("PRIME D'ANCIENNETE", BigDecimal.ZERO, bulletin.getPrimeanciennete(), bulletin.getPrimeanciennete(),BigDecimal.ZERO,null,null));
        listImprimBulletinPaie.add(ajouterImprimBulletinPaie( "INDEMNITE DE RESIDENCE", taux, bulletin.getIndemnitelogement(), bulletin.getIndemnitelogement(),BigDecimal.ZERO,null,null));
        listImprimBulletinPaie.add(ajouterImprimBulletinPaie("IND. DE TRANSPORT IMP", taux, bulletin.getIndemniteTransportImp(), bulletin.getIndemniteTransportImp(),BigDecimal.ZERO,null,null));
        listImprimBulletinPaie.add(ajouterImprimBulletinPaie( "PRIMES IMPOSABLES", taux, bulletin.getAutreIndemImposable(), bulletin.getAutreIndemImposable(),BigDecimal.ZERO,null,null));

        List<Rubrique> listPrimeImp=new ArrayList<Rubrique>();
        listPrimeImp=rubriqueService.getRubriquesActivesType(1);
        for(Rubrique rubrique : listPrimeImp){
            List<PrimePersonnel> listprimepersonnel=new ArrayList<PrimePersonnel>() ;
            listprimepersonnel=	primePersonnelRepository.findByContratPersonnelIdAndPeriodePaieIdAndPrimeId(bulletin.getContratPersonnel().getId(),bulletin.getPeriodePaie().getId(),rubrique.getId());
            if(listprimepersonnel.size()>0 &&listprimepersonnel.get(0) !=null){
                if(listprimepersonnel.get(0).getPrime().getTaux()!=null)
                    listImprimBulletinPaie.add(ajouterImprimBulletinPaie(listprimepersonnel.get(0).getPrime().getLibelle(),BigDecimal.valueOf(listprimepersonnel.get(0).getValeur()),listprimepersonnel.get(0).getMontant(),listprimepersonnel.get(0).getMontant(),BigDecimal.ZERO,null,null));
                else
                    listImprimBulletinPaie.add(ajouterImprimBulletinPaie(listprimepersonnel.get(0).getPrime().getLibelle(),taux,listprimepersonnel.get(0).getMontant(),listprimepersonnel.get(0).getMontant(),BigDecimal.ZERO,null,null));
            }
        }

        List<Rubrique> listPrimeImp1=new ArrayList<Rubrique>();
        listPrimeImp1=rubriqueService.getRubriquesActivesType(3);
        for(Rubrique rubrique : listPrimeImp1){
            List<PrimePersonnel> listprimepersonnel1=new ArrayList<PrimePersonnel>() ;
            listprimepersonnel1=	primePersonnelRepository.findByContratPersonnelIdAndPeriodePaieIdAndPrimeId(bulletin.getContratPersonnel().getId(),bulletin.getPeriodePaie().getId(),rubrique.getId());
            if(listprimepersonnel1.size()>0 &&listprimepersonnel1.get(0) !=null){
                listImprimBulletinPaie.add(ajouterImprimBulletinPaie(listprimepersonnel1.get(0).getPrime().getLibelle(),taux,listprimepersonnel1.get(0).getMontant().subtract(listprimepersonnel1.get(0).getPrime().getMtExedent()),listprimepersonnel1.get(0).getMontant().subtract(listprimepersonnel1.get(0).getPrime().getMtExedent()),BigDecimal.ZERO,null,null));
            }
        }

        listImprimBulletinPaie.add(ajouterImprimBulletinPaie("***** Salaire Brut Imposable ******",BigDecimal.ZERO,BigDecimal.ZERO,bulletin.getBrutImposable(),BigDecimal.ZERO,null,null));
        listImprimBulletinPaie.add(ajouterImprimBulletinPaie("IND. DE TRANSPORT NON IMPOS*",BigDecimal.ZERO,BigDecimal.ZERO,bulletin.getIndemniteTransport(),BigDecimal.ZERO,null,null));



        List<Rubrique> listPrimeImpnon=new ArrayList<Rubrique>();
        listPrimeImpnon=rubriqueService.getRubriquesActivesType(2);
        for(Rubrique rubrique : listPrimeImpnon){
            List<PrimePersonnel> listprimepersonnel=new ArrayList<PrimePersonnel>() ;
            listprimepersonnel=	primePersonnelRepository.findByContratPersonnelIdAndPeriodePaieIdAndPrimeId(bulletin.getContratPersonnel().getId(),bulletin.getPeriodePaie().getId(),rubrique.getId());
            if(listprimepersonnel.size()>0 &&listprimepersonnel.get(0) !=null){
                listImprimBulletinPaie.add(ajouterImprimBulletinPaie(listprimepersonnel.get(0).getPrime().getLibelle(),taux,listprimepersonnel.get(0).getMontant(),bulletin.getBrutImposable(),BigDecimal.ZERO ,null,null));

            }
        }
        List<Rubrique> listPrimeImp12=new ArrayList<Rubrique>();
        listPrimeImp12=rubriqueService.getRubriquesActivesType(3);
        for(Rubrique rubrique : listPrimeImp12){
            List<PrimePersonnel> listprimepersonnel1=new ArrayList<PrimePersonnel>() ;
            listprimepersonnel1=	primePersonnelRepository.findByContratPersonnelIdAndPeriodePaieIdAndPrimeId(bulletin.getContratPersonnel().getId(),bulletin.getPeriodePaie().getId(),rubrique.getId());
            if(listprimepersonnel1.size()>0 &&listprimepersonnel1.get(0) !=null){
                listImprimBulletinPaie.add(ajouterImprimBulletinPaie(listprimepersonnel1.get(0).getPrime().getLibelle(),taux,listprimepersonnel1.get(0).getMontant().subtract(listprimepersonnel1.get(0).getPrime().getMtExedent()),listprimepersonnel1.get(0).getMontant().subtract(listprimepersonnel1.get(0).getPrime().getMtExedent()),BigDecimal.ZERO,null,null));

            }
        }
        listImprimBulletinPaie.add(ajouterImprimBulletinPaie("***** Salaire Brut Non Imposable ******",taux,bulletin.getBrutNonImposable(),bulletin.getBrutNonImposable(),BigDecimal.ZERO,null,null));

        List<Rubrique> listPrimeG=new ArrayList<Rubrique>();
        listPrimeG=rubriqueService.getRubriquesActivesType(5);
        for(Rubrique rubrique : listPrimeG){
            List<PrimePersonnel> listprimepersonnel=new ArrayList<PrimePersonnel>() ;
            listprimepersonnel=	primePersonnelRepository.findByContratPersonnelIdAndPeriodePaieIdAndPrimeId(bulletin.getContratPersonnel().getId(),bulletin.getPeriodePaie().getId(),rubrique.getId());
            if(listprimepersonnel.size()>0 &&listprimepersonnel.get(0) !=null){
                listImprimBulletinPaie.add(ajouterImprimBulletinPaie(listprimepersonnel.get(0).getPrime().getLibelle(),BigDecimal.ZERO,listprimepersonnel.get(0).getMontant(),listprimepersonnel.get(0).getMontant(),BigDecimal.ZERO,null,null));
            }
        }
        listImprimBulletinPaie.add(ajouterImprimBulletinPaie(" I.T.S ",BigDecimal.valueOf(1.2),bulletin.getBrutImposable(),BigDecimal.ZERO,bulletin.getIts(),null,null));
        listImprimBulletinPaie.add(ajouterImprimBulletinPaie(" I.G.R ",BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,bulletin.getIgr(),null,null));
        listImprimBulletinPaie.add(ajouterImprimBulletinPaie(" CONTRIBUTION NATIONALE ",BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,bulletin.getCn(),null,null));
        listImprimBulletinPaie.add(ajouterImprimBulletinPaie(" RETRAITE CNPS  ",BigDecimal.ZERO,bulletin.getBasecnps(),BigDecimal.ZERO,bulletin.getCn(),null,null));
        listImprimBulletinPaie.add(ajouterImprimBulletinPaie(" IMPOTS/SALAIRE LOCAL ",BigDecimal.ZERO,bulletin.getBasecnps(),BigDecimal.ZERO,bulletin.getCn(),null,null));

        bulletin.setListImprimBulletinPaie(listImprimBulletinPaie);


        Date dateRetourDernierConge = null;
        if(bulletin.getContratPersonnel().getPersonnel().getDateRetourcge()==null)
        {logger.info("**********************************************g suiiiiiiiiiiiiii");
            dateRetourDernierConge = bulletin.getContratPersonnel().getPersonnel().getDateArrivee();}

        else
        {dateRetourDernierConge = bulletin.getContratPersonnel().getPersonnel().getDateRetourcge();}
        int tps= ProvisionConge.calculerTempsPresence(dateRetourDernierConge, bulletin.getPeriodePaie().getDatefin());
        bulletin.setNbcongedu(String.valueOf(bulletin.getTempsOfpresence()));
        bulletin.setTpsdepresence(String.valueOf(bulletin.getMoisOfpresence()));




        return listImprimBulletinPaie;
    }

    private ImprimBulletinPaie ajouterImprimBulletinPaie(String libelle,
                                                         BigDecimal taux, BigDecimal base, BigDecimal gain, BigDecimal retenue, BigDecimal tauxPatron, BigDecimal retenuePatron) {
        ImprimBulletinPaie imprimBulletinPaie = new ImprimBulletinPaie();
        imprimBulletinPaie.setLibelle(libelle);
        imprimBulletinPaie.setTaux(taux);
        imprimBulletinPaie.setBase(base);
        // Si gain ou retenue est null, mettre 0.0 comme valeur par défaut
        imprimBulletinPaie.setGain((gain != null) ? gain : BigDecimal.ZERO);
        imprimBulletinPaie.setRetenue((retenue != null) ? retenue : BigDecimal.ZERO);
        imprimBulletinPaie.setTauxPatron((tauxPatron != null) ? tauxPatron : BigDecimal.ZERO);
        imprimBulletinPaie.setRetenuePatron((retenuePatron != null) ? retenuePatron : BigDecimal.ZERO);
        return imprimBulletinPaie;
    }



    @Override
    public BulletinSpecialeDTO generateEmployeLivreDePaie(Pageable pageable) {
        BulletinSpecialeDTO bulletinDTO = new BulletinSpecialeDTO();
        List<BulletinSpeciale> bullList = new ArrayList<BulletinSpeciale>();
//		for(LivreDePaieV2 livre : livredepaieListV2)

        for(LivreDePaieSpeciale livre : livreDePaieSpeciales){
            BulletinSpeciale bull=  bulletinSpecialeRepository.findByBulletinAndPersonnelCalcultrue(livre.getContratPersonnel().getEmployee().getId(),livre.getPeriodePaie().getId());
            if(bull==null){

            }else{
                if(!bull.getSpecialContract().getActif())
                    bulletinSpecialeRepository.delete(bull);
                else
                    livre.getBulletinSpeciale().setId(bull.getId());
            }

            bullList.add(livre.getBulletinSpeciale());
        }

        bulletinSpecialeRepository.saveAll(bullList);
        int start =(int) pageable.getOffset();Page<BulletinSpeciale> pageImpianto=null;
        int end = (start + (int) pageable.getPageSize()) > bullList.size() ? bullList.size() : (start + pageable.getPageSize());
        pageImpianto=new PageImpl<BulletinSpeciale>(bullList.subList(start, end), pageable,bullList.size());

        bulletinDTO.setRows(pageImpianto.getContent());
        bulletinDTO.setTotal(pageImpianto.getTotalElements());


        bulletinDTO.setResult("Bulletin generes avec succes");
        return bulletinDTO;
    }
    @Override

    public BulletinPaieDTO findbulletin(Long payrollId) {
        BulletinPaieDTO response = new BulletinPaieDTO();

        Optional<BulletinPaie> opt = bulletinPaieRepository.findById(payrollId);

        if (!opt.isPresent()) {
            response.setRow(null);
            response.setTotal(0L);
            response.setResult(false);
            response.setStatus(false);
            response.setMessage("Aucun bulletin trouvé pour l'id " + payrollId);
            return response;
        }

        BulletinPaie bulletinPaie = opt.get();
        response.setRow(bulletinPaie);
        response.setTotal(1L);
        response.setResult(true);
        response.setStatus(true);
        return response;
    }

    public BulletinPaieDTO loadBulletinPaiechearch(Pageable pageable, String valeurarechercher) {
        BulletinPaieDTO bulletinPaieDTO = new BulletinPaieDTO();
        List<BulletinPaie> firstlist=new ArrayList<BulletinPaie>();

        Page<BulletinPaie> page = bulletinPaieRepository.findByContratPersonnelPersonnelNomContainingIgnoreCase(pageable,valeurarechercher);
        bulletinPaieDTO.setRows(page.getContent());
        bulletinPaieDTO.setTotal(page.getTotalElements());
        logger.info(new StringBuilder().append(">>>>> UTILISATEURS CHARGES AVEC SUCCES").toString());
        return bulletinPaieDTO;
    }


//	@Override
//	public BulletinPaieDTO loadBulletinPaie(Pageable pageable, PeriodePaie maperiode, String search) {
//		BulletinPaieDTO bulletinPaieDTO = new BulletinPaieDTO();
//		Page<BulletinPaie> page = bulletinPaieRepository.findByPeriodePaieIdAndContratPersonnelPersonnelNomIgnoreCaseContainingOrderByContratPersonnelPersonnelNomAsc(pageable, maperiode.getId(), search);
//		bulletinPaieDTO.setRows(page.getContent());
//		bulletinPaieDTO.setTotal(page.getTotalElements());
//		logger.info(new StringBuilder().append(">>>>> UTILISATEURS CHARGES AVEC SUCCES").toString());
//		return bulletinPaieDTO;
//	}

    @Override
    public BulletinPaieDTO loadBulletinPaie(Pageable pageable,PeriodePaie maperiode, String search) {
        // TODO Auto-generated method stub
        BulletinPaieDTO bulletinPaieDTO = new BulletinPaieDTO();
        Page<BulletinPaie> page = bulletinPaieRepository.findByPeriodePaieIdAndContratPersonnelPersonnelNomIgnoreCaseContaining(pageable, maperiode.getId(), search);
        //Page<BulletinPaie> page = bulletinPaieRepository.chercherParNom(maperiode.getId(), "",pageable);
        List<BulletinPaie> bulletins = page.getContent();
        enrichBulletinsWithPrimeLists(bulletins, maperiode);
        bulletinPaieDTO.setRows(bulletins);
        bulletinPaieDTO.setTotal(page.getTotalElements());
        logger.info(new StringBuilder().append(">>>>> UTILISATEURS CHARGES AVEC SUCCES").toString());
        return bulletinPaieDTO;
    }

    @Override
    public BulletinSpecialeDTO loadBulletinSpeciale(Pageable pageable, PeriodePaie maperiode, String search) {
        BulletinSpecialeDTO bulletinPaieDTO = new BulletinSpecialeDTO();
        Page<BulletinSpeciale> page = bulletinSpecialeRepository.findByPeriodePaieIdAndSpecialContractEmployeeNomCompletIgnoreCaseContaining(pageable, maperiode.getId(), search);
        //Page<BulletinPaie> page = bulletinPaieRepository.chercherParNom(maperiode.getId(), "",pageable);
        bulletinPaieDTO.setRows(page.getContent());
        bulletinPaieDTO.setTotal(page.getTotalElements());
        logger.info(new StringBuilder().append(">>>>> UTILISATEURS CHARGES AVEC SUCCES").toString());
        return bulletinPaieDTO;
    }


    public BulletinSpecialeDTO loadBulletinSpeciale(Pageable pageable, PeriodePaie maperiode) {
        BulletinSpecialeDTO bulletinPaieDTO = new BulletinSpecialeDTO();
        Page<BulletinSpeciale> page = bulletinSpecialeRepository.findByPeriodePaieId(pageable, maperiode.getId());
        //Page<BulletinPaie> page = bulletinPaieRepository.chercherParNom(maperiode.getId(), "",pageable);
        bulletinPaieDTO.setRows(page.getContent());
        bulletinPaieDTO.setTotal(page.getTotalElements());
        logger.info(new StringBuilder().append(">>>>> UTILISATEURS CHARGES AVEC SUCCES").toString());
        return bulletinPaieDTO;
    }

//	@Override
//	public BulletinPaieDTO findAllfilter(Map<String, String> filters, Pageable pageable) {
//		BulletinPaieDTO bulletinPaieDTO = new BulletinPaieDTO();
//		Specification<BulletinPaie> specification = GenericSpecifications.fromMap(filters);
//		Page<BulletinPaie> page = bulletinPaieRepository.findAll(specification, pageable);
//	//	Page<BulletinPaie> page = bulletinPaieRepository.chercherParNom(maperiode.getId(), "",pageable);
//		bulletinPaieDTO.setRows(page.getContent());
//		bulletinPaieDTO.setTotal(page.getTotalElements());
//		logger.info(new StringBuilder().append(">>>>> UTILISATEURS CHARGES AVEC SUCCES").toString());
//		return bulletinPaieDTO;
//		//return null;
//	}

	/*@Override
	public List<BulletinPaie> findAllBulletinByPeriodePaieForLivrePaieforBanque(Long idPeriodePaie, boolean idBanque) {
		// TODO Auto-generated method stub
		List<BulletinPaie> listBulletin = new ArrayList<BulletinPaie>();
		try{
			listBulletin = bulletinPaieRepository.findByPeriodePaieIdAndCalculerTrue(idPeriodePaie,idBanque,sortByPersonnelAsc());
			logger.info(listBulletin.size() + " Bulletin(s) pa periode actif(s) a / ont ete liste(s) avec succes");
		} catch(Exception ex){
			ex.getMessage();
			ex.getStackTrace();
			System.out.println("----------------------liste des bulletins" +ex.getMessage());

		}
		return listBulletin;
	}*/


    private Sort sortByPersonnelAsc() {
        return Sort.by(Sort.Direction.ASC, "personnel.id");
    }
    @Override
    public BulletinPaie findBulletinByPeriodePaieAndPersonnel(PeriodePaie periodePaie, Personnel personnel) {
        // TODO Auto-generated method stub
        BulletinPaie bulletin = new BulletinPaie();
        try{
            bulletin =bulletinPaieRepository.findByBulletinAndPersonnel(personnel.getId(), periodePaie.getId());
            logger.info(bulletin.getId() + " Bulletin(s) pa periode actif(s) a / ont ete liste(s) avec succes");
        } catch(Exception ex){
            ex.getMessage();
            ex.getStackTrace();
            System.out.println("----------------------liste des bulletins" +ex.getMessage());

            logger.error("une erreur a ete detectee lors de la recherche des bulletins par periode");
        }
        return bulletin;
    }


    private BigDecimal safe(BigDecimal val) {
        return val == null ? BigDecimal.ZERO : val;
    }

    //@SuppressWarnings({ "unused", "null" })
    @Override
    public LivreDePaieDTO  genererMois1(Pageable pageable, Long idPeriode) {
        logger.error(new StringBuilder().append(">>>>>  PREPARATION DE CALCUL BULLETIN [PERIODE : ").append(idPeriode).toString());
        // TODO Auto-generated method stub

        FileOutputStream fileOut=null;
        StringBuilder sb = new StringBuilder();
        BulletinPaieDTO bulletinPaiedto = new BulletinPaieDTO();
        LivreDePaieDTO livreDEPaieList = new LivreDePaieDTO();
        livredepaieList = new ArrayList<LivreDePaie>();
        bulletinpaieList = new ArrayList<BulletinPaie>();
        PeriodePaie periodePaieActif = new PeriodePaie(); PeriodePaie periodePaiefind= new PeriodePaie();
        Personnel personnel = new Personnel();
        List<Personnel> personnelList = new ArrayList<Personnel>();
        List<Personnel> personnelListTrt = new ArrayList<Personnel>();
        List<ContratPersonnel> ctratpersonnelListTrt = new ArrayList<ContratPersonnel>();
        ContratPersonnel ctratpersonnel = new ContratPersonnel();
        ContratPersonnel ctratpersonnelFind = new ContratPersonnel();
        periodePaieActif=periodePaieRepository.findById(idPeriode).orElseThrow(() -> new EntityNotFoundException("ContratPersonnel not found for id " + idPeriode));

        personnelList = personnelRepository.findByStatutAndRetraitEffectOrderByNomAsc(true,false);
        for(int i = 0; i < personnelList.size(); i++){

            ctratpersonnelFind=contratPersonnelRepository.findByPersonnelIdAndStatut(personnelList.get(i).getId(),true);
            if(ctratpersonnelFind!=null)
                personnelListTrt.add(ctratpersonnelFind.getPersonnel());
            logger.info("*****************************************personnel list******"+ctratpersonnelListTrt.toString());

        }

        for(Personnel person : personnelListTrt){

            BulletinPaie detailsbull = new BulletinPaie();
            float nbrepart =calculNbrepart(person.getNombrEnfant(),person);

            ContratPersonnel ctratpersonnellz = new ContratPersonnel();
            ctratpersonnellz=contratPersonnelRepository.findByPersonnelIdAndStatut(person.getId(),true);
            if(ctratpersonnellz.getStatut()==false)ctratpersonnellz=null;
            long anneesAnciennete = ChronoUnit.YEARS.between(ctratpersonnellz.getPersonnel().getDateArrivee().toInstant()
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate(), LocalDate.now() );

            //BigDecimal[]  ancienete=calculAnciennete(ctratpersonnellz.getCategorie().getSalaireDeBase(),ctratpersonnellz.getPersonnel().getDateArrivee());
            BigDecimal newancienete;
            if(ctratpersonnellz.getAncienneteInitial()!=0) {
                newancienete= BigDecimal.valueOf( anneesAnciennete).add(BigDecimal.valueOf(ctratpersonnellz.getAncienneteInitial()));
            }else{
                newancienete=BigDecimal.valueOf(anneesAnciennete);
            }
            BigDecimal anc=newancienete;

            if(ctratpersonnellz.getCategorie().getSalaireDeBase()!=null){
                ctratpersonnellz.getCategorie().getSalaireDeBase();
            }


            BigDecimal indemLogt=BigDecimal.ZERO;
            if(ctratpersonnellz.getCategorie().getIndemniteLogement()!=null){
                indemLogt=ctratpersonnellz.getCategorie().getIndemniteLogement();
            }else{
                indemLogt=BigDecimal.ZERO;
            }



            List<Echelonnement> monEchelonnment= echelonnementRepository.findByPretPersonnelPersonnelIdAndPeriodePaieId(ctratpersonnellz.getPersonnel().getId(), periodePaieActif.getId());
            BigDecimal somavsAcpte=BigDecimal.ZERO;BigDecimal somalios=BigDecimal.ZERO;
            if(monEchelonnment.size()>0){
                for(int k = 0; k < monEchelonnment.size(); k++){
                    Echelonnement monechel= new Echelonnement();
                    if(monEchelonnment.get(k).getPretPersonnel().getPret().getId()==2L){
                        int finalK1 = k;
                        monechel=echelonnementRepository.findById(monEchelonnment.get(k).getId()).orElseThrow(() -> new EntityNotFoundException("monEchelonnment not found for id " + monEchelonnment.get(finalK1).getId()));
                        monechel.setPaye(true);
                        monechel=echelonnementRepository.save(monechel);
                        somavsAcpte=monEchelonnment.get(k).getMontant().add(somavsAcpte);
                    }
                    // PRET ALOES
                    if(monEchelonnment.get(k).getPretPersonnel().getPret().getId()==1L ||monEchelonnment.get(k).getPretPersonnel().getPret().getId()==3L ){
                        int finalK = k;
                        monechel=echelonnementRepository.findById(monEchelonnment.get(k).getId()).orElseThrow(() -> new EntityNotFoundException("monEchelonnment not found for id " + monEchelonnment.get(finalK).getId()));
                        monechel.setPaye(true);
                        monechel=echelonnementRepository.save(monechel);
                        somalios=monEchelonnment.get(k).getMontant().add(somalios);
                    }
                }
            }

            BulletinPaie	 bulletinpaiePrec=bulletinPaieRepository.findByBulletinAndPersonnelCloture(ctratpersonnellz.getPersonnel().getId(), periodePaieActif.getId()-1L)
                    .stream().findFirst().orElse(null);
            int countbull=0;
            countbull=bulletinPaieRepository.findNbrebulletinTrueCount(ctratpersonnellz.getId());

            PlanningConge     planningConge = planningCongeRepository.findByContratPersonnelAndStatut(ctratpersonnellz,true);
            TempEffectif tpeff;
            tpeff=tempeffectifRepository.findByPersonnelAndPeriodePaie(ctratpersonnellz.getPersonnel(), periodePaieActif);

				/* LivreDePaie livrePaiecalY = new LivreDePaie();
				 livrePaiecalY =calculbullFirst(ctratpersonnellz, periodePaieActif,op);*/
            LivreDePaie livrePaiecalR = new LivreDePaie();
            LivreDePaie livrePaiecal = null;  LivreDePaie livrePaiecalNow = null;

            //		 livrePaiecal = new LivreDePaie(ctratpersonnellz.getPersonnel().getMatricule(),ctratpersonnellz.getPersonnel().getNom()+" "+ctratpersonnellz.getPersonnel().getPrenom(), ctratpersonnellz.getPersonnel().getNombrePart(), op, ctratpersonnellz.getCategorie().getSalaireDeBase(),500BigDecimal.ZERO, ctratpersonnellz.getIndemniteLogement(),BigDecimal.ZERO, BigDecimal.ZERO,ctratpersonnellz,null,periodePaieActif);
            List<PrimePersonnel> listIndemniteBrut=new ArrayList<PrimePersonnel>();
            List<PrimePersonnel> listIndemniteNonBrut=new ArrayList<PrimePersonnel>();
            List<PrimePersonnel> listRetenueMutuelle=new ArrayList<PrimePersonnel>();
            List<PrimePersonnel> listRetenueSociale=new ArrayList<PrimePersonnel>();
            List<PrimePersonnel> listGainsNet=new ArrayList<PrimePersonnel>();
            List<PrimePersonnel> listIndemnite  =new ArrayList<PrimePersonnel>();
            listIndemnite =  primePersonnelRepository.findByContratPersonnelPersonnelIdAndPeriodePaieId(ctratpersonnellz.getPersonnel().getId(), periodePaieActif.getId());
            if(listIndemnite.size()>0){
                for(PrimePersonnel kprme:listIndemnite){
                    if(kprme.getPrime().getEtatImposition()==1)
                    {
                        listIndemniteBrut.add(kprme);
                    }
                    if(kprme.getPrime().getEtatImposition()==2)
                    {
                        listIndemniteNonBrut.add(kprme);
                    }
                    if(kprme.getPrime().getEtatImposition()==3)
                    {
                        if(kprme.getPrime().getMtExedent()!=null)
                            listIndemniteNonBrut.add(kprme);
                        listIndemniteBrut.add(kprme);
                    }
                    if(kprme.getPrime().getEtatImposition()==4)
                    {
                        listRetenueMutuelle.add(kprme);
                    }
                    if(kprme.getPrime().getEtatImposition()==5)
                    {
                        listGainsNet.add(kprme);
                    }
                    if(kprme.getPrime().getEtatImposition()==6)
                    {
                        listRetenueSociale.add(kprme);
                    }
                }

            }
            BigDecimal ancSafe = anc == null ? BigDecimal.ZERO : anc;
            int op;
            if (ancSafe.compareTo(BigDecimal.valueOf(2)) < 0) {
                op = 0;
            } else if (ancSafe.compareTo(BigDecimal.valueOf(25)) <= 0) {
                op = ancSafe.intValue(); // ⚠️ conversion
            } else {
                op = 25;
            }

            if(countbull==0){


                Float nbpart=calculNbrepart(person.getNombrEnfant(),person);


                livrePaiecalR = new LivreDePaie(ctratpersonnellz.getPersonnel().getMatricule(),ctratpersonnellz.getPersonnel().getNom()+" "+ctratpersonnellz.getPersonnel().getPrenom(),nbpart , op, ctratpersonnellz.getCategorie().getSalaireDeBase(),ctratpersonnellz.getSursalaire(), ctratpersonnellz.getIndemniteLogement(),BigDecimal.ZERO, BigDecimal.ZERO,ctratpersonnellz,null,periodePaieActif,listIndemniteBrut,listIndemniteNonBrut,listRetenueMutuelle,listGainsNet,listRetenueSociale);

                if ( tpeff==null){
                    livrePaiecalR = new LivreDePaie(ctratpersonnellz.getPersonnel().getMatricule(),ctratpersonnellz.getPersonnel().getNom()+" "+ctratpersonnellz.getPersonnel().getPrenom(), nbpart ,op, ctratpersonnellz.getCategorie().getSalaireDeBase(),ctratpersonnellz.getSursalaire(), ctratpersonnellz.getIndemniteLogement(),somavsAcpte, somalios,ctratpersonnellz,null,periodePaieActif,listIndemniteBrut,listIndemniteNonBrut,listRetenueMutuelle,listGainsNet,listRetenueSociale);
                }else{
                    livrePaiecalR = new LivreDePaie(ctratpersonnellz.getPersonnel().getMatricule(),ctratpersonnellz.getPersonnel().getNom()+" "+ctratpersonnellz.getPersonnel().getPrenom(),nbpart, op, ctratpersonnellz.getCategorie().getSalaireDeBase(),ctratpersonnellz.getSursalaire(), ctratpersonnellz.getIndemniteLogement(),somavsAcpte, somalios,ctratpersonnellz,tpeff,periodePaieActif,listIndemniteBrut,listIndemniteNonBrut,listRetenueMutuelle,listGainsNet,listRetenueSociale);
                }

            }else{

                System.out.println("########################################### DATE D'ARRIVEE ###########################"+ctratpersonnellz.getPersonnel().getDateArrivee());
                // 🔹 Ancienneté


                int op1= (int)anneesAnciennete;
                System.out.println("########################################### Anciennete ###########################"+op1);
                Float nbpart1=calculNbrepart(person.getNombrEnfant(),person);
                List<BulletinPaie> monbull=bulletinPaieRepository.findTop1ByContratPersonnelOrderByIdDesc(ctratpersonnellz);
                if(monbull.size()==0){} else{
                    if ( tpeff==null){
                        livrePaiecalR = new LivreDePaie(ctratpersonnellz.getPersonnel().getMatricule(),ctratpersonnellz.getPersonnel().getNom()+" "+ctratpersonnellz.getPersonnel().getPrenom(), nbpart1, op, ctratpersonnellz.getCategorie().getSalaireDeBase(),ctratpersonnellz.getSursalaire(), ctratpersonnellz.getIndemniteLogement(),somavsAcpte, somalios,ctratpersonnellz,null,periodePaieActif,listIndemniteBrut,listIndemniteNonBrut,listRetenueMutuelle,listGainsNet,listRetenueSociale);
                    }else{

                        livrePaiecalR = new LivreDePaie(ctratpersonnellz.getPersonnel().getMatricule(),ctratpersonnellz.getPersonnel().getNom()+" "+ctratpersonnellz.getPersonnel().getPrenom(),  nbpart1, op, ctratpersonnellz.getCategorie().getSalaireDeBase(),ctratpersonnellz.getSursalaire(), ctratpersonnellz.getIndemniteLogement(),somavsAcpte, somalios,ctratpersonnellz,tpeff,periodePaieActif,listIndemniteBrut,listIndemniteNonBrut,listRetenueMutuelle,listGainsNet,listRetenueSociale);

                    }

                }
            }
            livrePaiecalR.setPeriodePaie(periodePaieActif);
            livrePaiecalR.setCMUPatronal(livrePaiecalR.getCMUPatronal());
            livrePaiecalR.setCMUSalarial(livrePaiecalR.getCMUPatronal());
            livrePaiecalR.setContratPersonnel(ctratpersonnellz);
            livrePaiecalR.setJourTravail(livrePaiecalR.getJourTravail());
            livrePaiecalR.setTemptravail(livrePaiecalR.getTemptravail());
            livrePaiecalR.setIs(livrePaiecalR.getIs());
            detailsbull.setNombrePart(livrePaiecalR.getNombrePart());
            logger.info("########################################### BULLETIN EXISTANT NBRE PART ###########################"+detailsbull.getNombrePart());
            detailsbull.setAnciennete(livrePaiecalR.getAnciennete());
            detailsbull.setSalairbase(livrePaiecalR.getSalaireBase());
            detailsbull.setSursalaire(livrePaiecalR.getSursalaire());
            detailsbull.setPrimeanciennete(livrePaiecalR.getPrimeAnciennete());
            detailsbull.setIndemnitelogement(livrePaiecalR.getIndemniteLogement());
            detailsbull.setBrutImposable(livrePaiecalR.getBrutImposable());
            detailsbull.setBasecnps(livrePaiecalR.getBasecnps());
            detailsbull.setIts(livrePaiecalR.getIts());
            detailsbull.setCn(livrePaiecalR.getCn());
            detailsbull.setIgr(livrePaiecalR.getIgr());
            detailsbull.setTotalretenuefiscal(livrePaiecalR.getTotalRetenueFiscale());
            detailsbull.setCnps(livrePaiecalR.getCnps());
            detailsbull.setAutreIndemImposable(livrePaiecalR.getAutreIndemImposable());
            detailsbull.setAutreImposable(livrePaiecalR.getAutreImposable());
            detailsbull.setCongeAc(false);

            if(bulletinpaiePrec==null){

                detailsbull.setTempsOfpresence(livrePaiecalR.getTempspresence());
                detailsbull.setMoisOfpresence(livrePaiecalR.getMoisdepresence());
                BulletinPaie	 bulletinpaiePrecLev2=bulletinPaieRepository.findByBulletinAndPersonnelCloture(ctratpersonnellz.getPersonnel().getId(), periodePaieActif.getId()-2L)
                        .stream().findFirst().orElse(null);
                if(bulletinpaiePrecLev2==null){

                }
                else{
                    if(bulletinpaiePrecLev2.getCongeAc()==true){
                        detailsbull.setTempsOfpresence(0);
                        detailsbull.setMoisOfpresence(0);
                    }

                }


            }else{

                if(bulletinpaiePrec.getCongeAc()==true){
                    detailsbull.setTempsOfpresence(0);
                    detailsbull.setMoisOfpresence(0);
                }else{
                    detailsbull.setTempsOfpresence(livrePaiecalR.getTempspresence());
                    detailsbull.setMoisOfpresence((livrePaiecalR.getMoisdepresence()));
                }
            }
            BigDecimal cumulIgr = BigDecimal.ZERO;
            BigDecimal cumulIts = BigDecimal.ZERO;
            BigDecimal cumulCn = BigDecimal.ZERO;
            BigDecimal cumulCnps = BigDecimal.ZERO;
            BigDecimal cumulRetenuNet = BigDecimal.ZERO;
            BigDecimal salaireNet = BigDecimal.ZERO;

// récupération des bulletins de la période en cours et antérieurs
            List<BulletinPaie> bulletinPaieList = bulletinPaieRepository.findByPeriodePaieAnneeIdAndClotureTrueAndContratPersonnelPersonnelId(periodePaieActif.getAnnee().getId(),ctratpersonnellz.getPersonnel().getId());

            for (BulletinPaie bulletinPaie : bulletinPaieList) {

                cumulIgr = cumulIgr.add(safe(bulletinPaie.getIgr()));
                cumulIts = cumulIts.add(safe(bulletinPaie.getIts()));
                cumulCn  = cumulCn.add(safe(bulletinPaie.getCn()));
                cumulCnps = cumulCnps.add(safe(bulletinPaie.getCnps()));
                salaireNet = salaireNet.add(safe(bulletinPaie.getNetapayer()));
            }

            // Ajout du mois courant
            // Ajout du mois courant
            cumulIgr = cumulIgr.add(safe(livrePaiecalR.getIgr()));
            cumulIts = cumulIts.add(safe(livrePaiecalR.getIts()));
            cumulCn  = cumulCn.add(safe(livrePaiecalR.getCn()));
            cumulCnps = cumulCnps.add(safe(livrePaiecalR.getCnps()));
            salaireNet = salaireNet.add(safe(livrePaiecalR.getNetPayer()));
            // Calcul de la retenue nette
            cumulRetenuNet = safeSum(cumulIgr, cumulIts, cumulCn, cumulCnps);

// Mise à jour des champs du bulletin
            detailsbull.setCumulIgr(cumulIgr);
            detailsbull.setCumulIts(cumulIts);
            detailsbull.setCumulCn(cumulCn);
            detailsbull.setCumulCnpsSal(cumulCnps);
            detailsbull.setCumulSalaireNet(salaireNet);
            detailsbull.setCumulRetenueNet(cumulRetenuNet);
            detailsbull.setAvanceetacompte(livrePaiecalR.getAvceAcpte());
            detailsbull.setPretaloes(livrePaiecalR.getPretAlios());
            detailsbull.setCMUPatronal(livrePaiecalR.getCMUPatronal());
            detailsbull.setCMUSalarial(livrePaiecalR.getCMUSalarial());
            detailsbull.setCarec(livrePaiecalR.getCarec());
            detailsbull.setTotalretenue(livrePaiecalR.getTotalRetenue());
            detailsbull.setIndemniteRepresentation(livrePaiecalR.getIndemniteRepresentation());
            detailsbull.setIndemniteTransport(livrePaiecalR.getIndemniteTransport());
            detailsbull.setAutreNonImposable(livrePaiecalR.getAutreNonImposable());
            detailsbull.setBrutNonImposable(livrePaiecalR.getBrutNonImposable());
            detailsbull.setIndemniteRespons(livrePaiecalR.getIndemniteResponsabilte());
            detailsbull.setIndemniteTransportImp(livrePaiecalR.getIndemniteTransportImp());
            detailsbull.setRegularisation(livrePaiecalR.getRegularisation());
            detailsbull.setAutrePrelevement(livrePaiecalR.getAutrePrelevment());
            detailsbull.setNetapayer(livrePaiecalR.getNetPayer());
            detailsbull.setTotalbrut(livrePaiecalR.getTotalBrut());
            detailsbull.setImpotSalaire(livrePaiecalR.getIs());
            detailsbull.setTa(livrePaiecalR.getTa());
            detailsbull.setJourTravail(livrePaiecalR.getJourTravail());
            detailsbull.setTemptravail(livrePaiecalR.getTemptravail());
            detailsbull.setFpc(livrePaiecalR.getFpc());
            detailsbull.setImpotSalaire(livrePaiecalR.getIs());
            detailsbull.setFpcregul(livrePaiecalR.getFpcregul());
            detailsbull.setPrestationFamiliale(livrePaiecalR.getPrestationFamiliale());
            detailsbull.setAccidentTravail(livrePaiecalR.getAccidentTravail());
            detailsbull.setRetraite(livrePaiecalR.getRetraite());
            detailsbull.setTotalpatronal(livrePaiecalR.getTotalPatronal());
            detailsbull.setTotalmassesalarial(livrePaiecalR.getTotalMasseSalariale());
            detailsbull.setRetenueSociiale(livrePaiecalR.getRetenueSociiale());
            detailsbull.setCalculer(true);
            detailsbull.setCloture(false);
            detailsbull.setIsPatronal(livrePaiecalR.getIs());
            detailsbull.setPeriodePaie(livrePaiecalR.getPeriodePaie());
            detailsbull.setContratPersonnel(livrePaiecalR.getContratPersonnel());
            detailsbull.setJourTravail(livrePaiecalR.getJourTravail());
            // detailsbull.set(livrePaiecalD.getJourTravail());
            livrePaiecalR.setBullpaie(detailsbull);

            // bulletinpaie= bulletinPaieRepository.save(bulletinpaie);

            // livrePaiecal.setDetailsbull(bulletinpaie);
            //LivreDePaie livrePaie = new LivreDePaie(person.getMatricule(),person.getNom(), nbrepart, anc, ctratpersonnellz.getCategorie().getSalaireDeBase(),2000BigDecimal.ZERO, indemLogt, somavsAcpte, somalios);
            logger.info("*****************************************BULLETIN BULLETIN BULLETIN******************"+livrePaiecalR.toString());
            System.out.println("*****************************************BULLETIN BULLETIN BULLETIN******************"+livrePaiecalR.toString());
            livredepaieList.add(livrePaiecalR);
            // bulletinpaieList.add(bulletinpaie);
        }


        logger.info("*********************LISTE DES  BULLETIN********************############## LISTE DES  BULLETIN #############-----------"+livredepaieList.toString());
		/*} catch (Exception e) {
			// TODO: handle exception
			 livreDEPaieList.setResult(e.getMessage());
			 livreDEPaieList.setRows(livredepaieList);
		        livreDEPaieList.setResult("error");
		        livreDEPaieList.setTotal(livredepaieList.size());
		}*/
        int start = (int) pageable.getOffset();Page<LivreDePaie> pageImpianto=null;
        int end = (start + (int) pageable.getPageSize()) > livredepaieList.size() ? livredepaieList.size() : (start + pageable.getPageSize());
        pageImpianto=new PageImpl<LivreDePaie>(livredepaieList.subList(start, end), pageable,livredepaieList.size());
        //pageImpianto = new PageImpl<ContratPersonnel>(myList2);

        livreDEPaieList.setRows(pageImpianto.getContent());
        livreDEPaieList.setTotal(pageImpianto.getTotalElements());

        // livreDEPaieList.setRows(livredepaieList);
        // livreDEPaieList.setResult("success");
        // livreDEPaieList.setTotal(livredepaieList.size());

        System.out.println("FINISH"+ bulletinPaiedto.getRows());
        return livreDEPaieList;

    }



    private BigDecimal safeSum(BigDecimal... values) {
        BigDecimal result = BigDecimal.ZERO;
        for (BigDecimal v : values) {
            result = result.add(safeBigDecimal(v));
        }
        return result;
    }




    @Transactional
    public LivreDePaieDTO genererOptimiseMois1(Pageable pageable, Long idPeriode) {
        return genererOptimiseMoisInterne(pageable, idPeriode, null);
    }

    @Override
    public LivreDePaieDTO genererOptimiseMois1Selection(Pageable pageable, Long idPeriode, List<Long> idsPersonnel) {
        return genererOptimiseMoisInterne(pageable, idPeriode,
                idsPersonnel == null ? null : new HashSet<>(idsPersonnel), null, null, false);
    }

    /**
     * Simulation de salaire : exécute le même calcul que la génération mais
     * sans aucune persistance. Les rubriques fournies remplacent les primes
     * réelles du contrat pour la période, et les paramètres optionnels
     * (catégorie, sursalaire, transport, situation matrimoniale, enfants)
     * remplacent les valeurs du contrat/personnel le temps du calcul.
     */
    @Override
    public LivreDePaieDTO simulerBulletin(SimulationPaieRequest request) {
        LivreDePaieDTO err = new LivreDePaieDTO();
        err.setResult("echec");

        if (request == null || request.getIdPeriode() == null || request.getIdPersonnel() == null) {
            err.setRows(Collections.emptyList());
            return err;
        }

        Long idPeriode = request.getIdPeriode();
        Long idPersonnel = request.getIdPersonnel();

        ContratPersonnel contrat = contratPersonnelRepository.findByPersonnelIdAndStatut(idPersonnel, true);
        if (contrat == null) {
            logger.warn("[SIMULATION] Aucun contrat actif pour personnel id={}", idPersonnel);
            err.setRows(Collections.emptyList());
            return err;
        }

        PeriodePaie periode = periodePaieRepository.findById(idPeriode)
                .orElseThrow(() -> new EntityNotFoundException("PériodePaie not found: " + idPeriode));

        // Résoudre le salaire de base : priorité au montant saisi, sinon la catégorie choisie
        if (request.getSalaireBase() == null && request.getIdCategorie() != null) {
            try {
                com.nectux.mizan.hyban.personnel.entity.Categorie categorie =
                        categorieService.findCategorie(request.getIdCategorie());
                if (categorie != null) {
                    request.setSalaireBase(categorie.getSalaireDeBase());
                }
            } catch (Exception e) {
                logger.warn("[SIMULATION] Catégorie introuvable id={} — ignorée", request.getIdCategorie());
            }
        }

        // Construire les PrimePersonnel transitoires à partir des rubriques choisies.
        // rubriques == null  → conserver les primes réelles du contrat (pas d'override)
        // rubriques == []    → aucune rubrique dans la simulation
        Map<Long, List<PrimePersonnel>> override = null;
        List<PrimePersonnel> primesSimulation = null;
        if (request.getRubriques() != null) {
            primesSimulation = new ArrayList<>();
            for (SimulationPaieRequest.RubriqueMontant r : request.getRubriques()) {
                if (r == null || r.getRubriqueId() == null) continue;
                Rubrique rubrique = rubriqueService.findRubriqueID(r.getRubriqueId());
                if (rubrique == null) {
                    logger.warn("[SIMULATION] Rubrique introuvable id={} — ignorée", r.getRubriqueId());
                    continue;
                }
                PrimePersonnel pp = new PrimePersonnel();
                pp.setPrime(rubrique);
                pp.setMontant(r.getMontant() != null ? r.getMontant() : BigDecimal.ZERO);
                pp.setValeur(r.getValeur() != null ? r.getValeur() : 0);
                pp.setContratPersonnel(contrat);
                pp.setPeriode(periode);
                primesSimulation.add(pp);
            }
            override = new HashMap<>();
            override.put(idPersonnel, primesSimulation);
        }

        Map<Long, SimulationPaieRequest> simuParams = new HashMap<>();
        simuParams.put(idPersonnel, request);

        logger.info(">>> [SIMULATION] Bulletin pour personnel id={} (contrat {}) période {} : {} rubrique(s), "
                        + "salaireBase={}, sursalaire={}, transport={}, situation={}, enfants={}",
                idPersonnel, contrat.getId(), idPeriode,
                primesSimulation == null ? "réelles" : String.valueOf(primesSimulation.size()),
                request.getSalaireBase(), request.getSursalaire(), request.getIndemniteTransport(),
                request.getSituationMatrimoniale(), request.getNombreEnfants());

        PageRequest page = PageRequest.of(0, 10, Sort.Direction.DESC, "id");
        LivreDePaieDTO dto = genererOptimiseMoisInterne(page, idPeriode,
                Collections.singleton(idPersonnel), override, simuParams, true);

        // 🎯 Calcul à l'envers : si un net cible est fourni, converger le sursalaire
        //    jusqu'à ce que le net calculé atteigne la cible (même principe
        //    proportionnel que /calculalenvers : sursalaire += brutCible - brut).
        if (request.getNetCible() != null && request.getNetCible().signum() > 0) {
            for (int i = 0; i < 60; i++) {
                LivreDePaie row = (dto.getRows() != null && !dto.getRows().isEmpty())
                        ? dto.getRows().get(0) : null;
                BulletinPaie bull = (row != null) ? row.getBullpaie() : null;
                if (bull == null || bull.getNetapayer() == null
                        || bull.getNetapayer().signum() == 0 || bull.getBrutImposable() == null) {
                    break;
                }
                if (bull.getNetapayer().subtract(request.getNetCible()).abs()
                        .compareTo(BigDecimal.ONE) < 0) {
                    break; // convergé (écart < 1 FCFA)
                }
                BigDecimal sursalCourant = request.getSursalaire() != null
                        ? request.getSursalaire()
                        : (contrat.getSursalaire() != null ? contrat.getSursalaire() : BigDecimal.ZERO);
                BigDecimal brutCible = request.getNetCible()
                        .multiply(bull.getBrutImposable())
                        .divide(bull.getNetapayer(), 2, RoundingMode.HALF_UP);
                request.setSursalaire(sursalCourant.add(brutCible.subtract(bull.getBrutImposable())));
                dto = genererOptimiseMoisInterne(page, idPeriode,
                        Collections.singleton(idPersonnel), override, simuParams, true);
            }
            logger.info(">>> [SIMULATION] Net cible {} → sursalaire calculé {}",
                    request.getNetCible(), request.getSursalaire());
        }

        dto.setResult("success");
        return dto;
    }

    private LivreDePaieDTO genererOptimiseMoisInterne(Pageable pageable, Long idPeriode, Set<Long> idsPersonnel) {
        return genererOptimiseMoisInterne(pageable, idPeriode, idsPersonnel, null, null, false);
    }

    /**
     * Cœur de calcul du livre de paie.
     *
     * @param idsPersonnel   null = tout l'effectif, sinon seulement ces personnels
     * @param primesOverride null = primes réelles de la période, sinon pour chaque
     *                       personnel (clé = id personnel) la liste de PrimePersonnel
     *                       à utiliser à la place (mode simulation)
     * @param simuParams     null = valeurs du contrat, sinon pour chaque personnel
     *                       (clé = id personnel) les paramètres de simulation :
     *                       salaire de base, sursalaire, transport, situation
     *                       matrimoniale, nombre d'enfants
     * @param simulation     true = calcul à blanc : aucune persistance (bulletins non
     *                       sauvegardés, échelonnements non marqués payés)
     */
    private LivreDePaieDTO genererOptimiseMoisInterne(Pageable pageable, Long idPeriode, Set<Long> idsPersonnel,
                                                       Map<Long, List<PrimePersonnel>> primesOverride,
                                                       Map<Long, SimulationPaieRequest> simuParams,
                                                       boolean simulation) {
        logger.info(">>>>> DÉBUT DE GÉNÉRATION DU BULLETIN [PÉRIODE : {}]", idPeriode);
        long startTime = System.currentTimeMillis();

        LivreDePaieDTO livreDEPaieList = new LivreDePaieDTO();
        // ⚠️ Liste LOCALE (pas le champ partagé `this.livredepaieList`) pour éviter
        //    les races entre appels concurrents (pagination, double-clic, etc.).
        List<LivreDePaie> livredepaieList = new ArrayList<LivreDePaie>();
        List<Erreur> erreurs = new ArrayList<>();
        // 1️⃣ Précharger la période
        PeriodePaie periodePaieActif = periodePaieRepository.findById(idPeriode)
                .orElseThrow(() -> new EntityNotFoundException("PériodePaie not found: " + idPeriode));

        // 2️⃣ Précharger tout le personnel actif
//        List<Personnel> personnelActifs = personnelRepository.findByStatutAndRetraitEffectOrderByNomAsc(true, false);
//        // Mode sélection : ne garder que les personnels demandés
//        final List<Personnel> personnelList = (idsPersonnel != null)
//                ? personnelActifs.stream()
//                        .filter(p -> idsPersonnel.contains(p.getId()))
//                        .collect(Collectors.toList())
//                : personnelActifs;
//        logger.info("📊 [DIAG] Personnel (statut=true, retraitEffect=false) : {} entrée(s)", personnelList.size());
//
//        // 3️⃣ Précharger tous les contrats actifs
//        List<ContratPersonnel> contrats = contratPersonnelRepository.findLastByStatutTrue();
//        logger.info("📊 [DIAG] Contrats (findLastByStatutTrue)             : {} entrée(s)", contrats.size());
//
//        // Décompte des contrats avec depart=true (utile pour comparer avec /api/personnels)
//        long contratsAvecDepart = contrats.stream()
//                .filter(c -> Boolean.TRUE.equals(c.getDepart()))
//                .count();
//        logger.info("📊 [DIAG] Dont contrats depart=true                    : {}", contratsAvecDepart);
//
//// 4️⃣ Créer une Map des contrats uniquement pour le personnel actif
//        // En cas de plusieurs contrats actifs pour un même personnel, on garde
//        // celui dont l'id est le plus élevé (= le plus récent).
//        Map<Long, ContratPersonnel> contratParPersonnel = contrats.stream()
//                .filter(c -> personnelList.contains(c.getPersonnel()))
//                .collect(Collectors.toMap(
//                        c -> c.getPersonnel().getId(),
//                        c -> c,
//                        (a, b) -> a.getId() >= b.getId() ? a : b
//                ));
//        logger.info("📊 [DIAG] Map contratParPersonnel (1 contrat / pers)   : {} entrée(s)", contratParPersonnel.size());
//
//        // Personnels actifs SANS contrat correspondant -> exclus du livre de paie.
//        long personnelsSansContrat = personnelList.stream()
//                .filter(p -> !contratParPersonnel.containsKey(p.getId()))
//                .count();
//        logger.info("📊 [DIAG] Personnels sans contrat dans la map          : {}", personnelsSansContrat);
////        Map<Long, ContratPersonnel> contratParPersonnel = contrats.stream()
////                .filter(c -> c.getPersonnel().getStatut() && !c.getPersonnel().getRetraitEffect())
////                .collect(Collectors.toMap(c -> c.getPersonnel().getId(), c -> c));
////		Map<Long, ContratPersonnel> contratParPersonnel = contrats.stream()
////				.collect(Collectors.toMap(c -> c.getPersonnel().getId(), c -> c));


// 2️⃣ Précharger les IDs du personnel actif (plus rapide et fiable que .contains() sur l'objet)
        Set<Long> activePersonnelIds = personnelRepository.findByStatutAndRetraitEffectOrderByNomAsc(true, false)
                .stream()
                .map(Personnel::getId)
                .collect(Collectors.toSet());

// 3️⃣ Précharger tous les contrats actifs
        List<ContratPersonnel> lescontrats = contratPersonnelRepository.findByStatutTrueAndDepartFalse();


        // 4️⃣ Précharger les primes
        List<PrimePersonnel> primes = primePersonnelRepository.findByPeriodePaieId(idPeriode);
        Map<Long, List<PrimePersonnel>> primesParContrat = primes.stream()
                .filter(p -> p.getContratPersonnel() != null)
                .collect(Collectors.groupingBy(p -> p.getContratPersonnel().getId()));
        Map<Long, List<PrimePersonnel>> primesParPersonnel = primes.stream()
                .filter(p -> p.getContratPersonnel() != null && p.getContratPersonnel().getPersonnel() != null)
                .collect(Collectors.groupingBy(p -> p.getContratPersonnel().getPersonnel().getId()));

        // 5️⃣ Précharger les echelonnements
        List<Echelonnement> echelonnements = echelonnementRepository.findByPeriodePaieId(idPeriode);
        Map<Long, List<Echelonnement>> echelParPersonnel = echelonnements.stream()
                .filter(e -> e.getPretPersonnel() != null
                        && e.getPretPersonnel().getPersonnel() != null)
                .collect(Collectors.groupingBy(
                        e -> e.getPretPersonnel().getPersonnel().getId()
                ));
//		Map<Long, List<Echelonnement>> echelParPersonnel = echelonnements.stream()
//				.collect(Collectors.groupingBy(e -> e.getPretPersonnel().getPersonnel().getId()));

        // 6️⃣ Précharger les bulletins existants pour cumul
        List<BulletinPaie> bulletinsExistants = bulletinPaieRepository
                .findByPeriodePaieAnneeIdAndClotureTrue(periodePaieActif.getAnnee().getId());
        Map<Long, List<BulletinPaie>> bulletinsParPersonnel = bulletinsExistants.stream()
                .collect(Collectors.groupingBy(b -> b.getContratPersonnel().getPersonnel().getId()));

        // 7️⃣ Précharger les temps effectifs
        List<TempEffectif> allTempEffectif = tempeffectifRepository.findByPeriodePaieId(idPeriode);
        Map<Long, TempEffectif> tempEffectifParPersonnel = allTempEffectif.stream()
                .filter(t -> t.getPersonnel() != null)
                .collect(Collectors.toMap(
                        t -> t.getPersonnel().getId(),
                        t -> t
                ));
//		Map<Long, TempEffectif> tempEffectifParPersonnel = allTempEffectif.stream()
//				.collect(Collectors.toMap(t -> t.getPersonnel().getId(), t -> t));


        // Récupérer tous les plannings actifs pour les contrats
        List<PlanningConge> allPlanningConge = planningCongeRepository.findByStatutTrue();
        Map<Long, PlanningConge> planningParContrat = allPlanningConge.stream()
                .collect(Collectors.toMap(p -> p.getContratPersonnel().getId(), p -> p));


        // 7️⃣ Traitement de chaque contrat
        int total = lescontrats.size();

        for (int i = 0; i < total; i++) {

            ContratPersonnel contrat = lescontrats.get(i);
            if (contrat == null || contrat.getPersonnel() == null) {
                Erreur derrrer=new Erreur();derrrer.setCode(Integer.parseInt("Ligne " + (i + 1)));derrrer.setMessage(" : contrat ou personnel absent");
                erreurs.add(derrrer);
                continue;
            }

            Personnel person = contrat.getPersonnel();
            Long personnelId = person.getId();
            String etape = "initialisation";

            logger.info("[{}/{}] EN COURS TRT : contrat id={}, {} {} (matricule {})",
                    i + 1, total, contrat.getId(),
                    person.getNom(), person.getPrenom(), person.getMatricule());

            if (i + 1 < total) {
                ContratPersonnel suivant = lescontrats.get(i + 1);
                if (suivant != null && suivant.getPersonnel() != null) {
                    Personnel p = suivant.getPersonnel();
                    logger.info("[{}/{}] PROCHAIN : contrat id={}, {} {} (matricule {})",
                            i + 2, total, suivant.getId(),
                            p.getNom(), p.getPrenom(), p.getMatricule());
                }
            } else {
                logger.info("Dernier contrat à traiter.");
            }

            try {
            // 🔹 Ancienneté
                etape = "ancienneté";
            long anneesAnciennete = ChronoUnit.YEARS.between(
                    contrat.getPersonnel().getDateArrivee().toInstant().atZone(ZoneId.systemDefault()).toLocalDate(),
                    LocalDate.now()
            );
            int anciennete = (int) (anneesAnciennete + contrat.getAncienneteInitial());
            int op = anciennete < 2 ? 0 : Math.min(anciennete, 25);

            // 🔹 Paramètres de simulation éventuels (salaire de base, sursalaire,
            //    transport, situation matrimoniale, nombre d'enfants)
            SimulationPaieRequest simu = (simuParams != null) ? simuParams.get(person.getId()) : null;
            BigDecimal salaireBaseEff = (simu != null && simu.getSalaireBase() != null)
                    ? simu.getSalaireBase()
                    : contrat.getCategorie().getSalaireDeBase();
            BigDecimal sursalaireEff = (simu != null && simu.getSursalaire() != null)
                    ? simu.getSursalaire()
                    : contrat.getSursalaire();
            if (simu != null) {
                // Champ @Transient du contrat : jamais persisté, lu par LivreDePaie.calculTransport
                contrat.setIndemniteTransportSimulation(simu.getIndemniteTransport());
            }

            // 🔹 Nombre de parts
            etape = "nombre de parts";
            float nbPart;
            if (simu != null) {
                Integer enfantsEff = simu.getNombreEnfants() != null ? simu.getNombreEnfants() : person.getNombrEnfant();
                Integer situationEff = simu.getSituationMatrimoniale() != null ? simu.getSituationMatrimoniale() : person.getSituationMatrimoniale();
                nbPart = calculNbrepartValeurs(enfantsEff, situationEff);
            } else {
                nbPart = calculNbrepart(person.getNombrEnfant(), person);
            }

            // 🔹 Primes et retenues
                etape = "primes et retenues";
            List<PrimePersonnel> primesPersContrat = primesParContrat.getOrDefault(contrat.getId(), Collections.emptyList());
            List<PrimePersonnel> primesPersPersonnel = primesParPersonnel.getOrDefault(person.getId(), Collections.emptyList());
            Map<Long, PrimePersonnel> primesFusionnees = new LinkedHashMap<Long, PrimePersonnel>();

            for (PrimePersonnel primePers : primesPersContrat) {
                if (primePers != null && primePers.getPrime() != null && primePers.getPrime().getId() != null) {
                    primesFusionnees.put(primePers.getPrime().getId(), primePers);
                }
            }
            for (PrimePersonnel primePers : primesPersPersonnel) {
                if (primePers != null && primePers.getPrime() != null && primePers.getPrime().getId() != null) {
                    Long primeId = primePers.getPrime().getId();
                    PrimePersonnel existante = primesFusionnees.get(primeId);
                    if (existante == null) {
                        primesFusionnees.put(primeId, primePers);
                    } else {
                        double montantExistant = existante.getMontant() != null ? existante.getMontant().doubleValue() : 0d;
                        double montantPersonnel = primePers.getMontant() != null ? primePers.getMontant().doubleValue() : 0d;
                        if (montantExistant <= 0d && montantPersonnel > 0d) {
                            primesFusionnees.put(primeId, primePers);
                        }
                    }
                }
            }

            // En mode simulation, la liste des rubriques fournie remplace les primes réelles
            List<PrimePersonnel> primesPers = (primesOverride != null && primesOverride.containsKey(person.getId()))
                    ? new ArrayList<PrimePersonnel>(primesOverride.get(person.getId()))
                    : new ArrayList<PrimePersonnel>(primesFusionnees.values());
            if (primesPersContrat.size() != primesPers.size()) {
                logger.warn("[PRIMES] Fusion contrat+personnel pour {} (contratId={}) : {} prime(s) contrat, {} après fusion",
                        person.getMatricule(), contrat.getId(), primesPersContrat.size(), primesPers.size());
            }
            List<PrimePersonnel> listIndemniteBrut = new ArrayList<>();
            List<PrimePersonnel> listIndemniteNonBrut = new ArrayList<>();
            List<PrimePersonnel> listRetenueMutuelle = new ArrayList<>();
            List<PrimePersonnel> listRetenueSociale = new ArrayList<>();
            List<PrimePersonnel> listGainsNet = new ArrayList<>();

            for (PrimePersonnel kprme : primesPers) {
                switch (kprme.getPrime().getEtatImposition()) {
                    case 1 -> listIndemniteBrut.add(kprme);
                    case 2 -> listIndemniteNonBrut.add(kprme);
                    case 3 -> {
                        listIndemniteBrut.add(kprme);
                        if (kprme.getPrime().getMtExedent() != null) {
                            listIndemniteNonBrut.add(kprme);
                        }
                    }
                    case 4 -> listRetenueMutuelle.add(kprme);
                    case 5 -> listGainsNet.add(kprme);
                    case 6 -> listRetenueSociale.add(kprme);
                }
            }

            // 🔹 Echelonnements
                etape = "échelonnements";
            List<Echelonnement> echelsPers = echelParPersonnel.getOrDefault(person.getId(), Collections.emptyList());
            BigDecimal somAvance = BigDecimal.ZERO;
            BigDecimal somPretAlios = BigDecimal.ZERO;

            // Marquer les échelonnements comme payés directement en mémoire
            for (Echelonnement e : echelsPers) {

                long pretId = e.getPretPersonnel().getPret().getId();
                BigDecimal montant = safe(e.getMontant());

                if (pretId == 2L) { // AVANCE
                    somAvance = somAvance.add(montant);
                    if (!simulation) e.setPaye(true);

                } else if (pretId == 1L || pretId == 3L) { // PRET ALOES
                    somPretAlios = somPretAlios.add(montant);
                    if (!simulation) e.setPaye(true);
                }
            }
                etape = "marquage des échelonnements";
            if (!simulation && !echelsPers.isEmpty()) {
                echelonnementRepository.saveAll(echelsPers);
            }
//			BigDecimal somAvance = echelsPers.stream()
//					.filter(e -> e.getPretPersonnel().getPret().getId() == 2L)
//					.mapToBigDecimal(Echelonnement::getMontant).sum();
//			BigDecimal somPretAlios = echelsPers.stream()
//					.filter(e -> e.getPretPersonnel().getPret().getId() == 1L || e.getPretPersonnel().getPret().getId() == 3L)
//					.mapToBigDecimal(Echelonnement::getMontant).sum();
                etape = "comptage des bulletins";
            int countbull=0;
            countbull=bulletinPaieRepository.findNbrebulletinTrueCount(contrat.getId());

            PlanningConge planningConge = planningParContrat.get(contrat.getId());

            TempEffectif tpeff=tempEffectifParPersonnel.get(person.getId());

             etape = "bulletin clôturé N-1";
            BulletinPaie	 bulletinpaiePrec=bulletinPaieRepository.findByBulletinAndPersonnelCloture(contrat.getPersonnel().getId(), periodePaieActif.getId()-1L)
                    .stream().findFirst().orElse(null);

            LivreDePaie livrePaiecalR = new LivreDePaie();

            if(countbull==0){

                Float nbpart=nbPart;
                etape = "calcul du livre de paie";
                livrePaiecalR = new LivreDePaie(contrat.getPersonnel().getMatricule(),contrat.getPersonnel().getNom()+" "+contrat.getPersonnel().getPrenom(),nbpart , op, salaireBaseEff,sursalaireEff, contrat.getIndemniteLogement(),BigDecimal.ZERO, BigDecimal.ZERO,contrat,null,periodePaieActif,listIndemniteBrut,listIndemniteNonBrut,listRetenueMutuelle,listGainsNet,listRetenueSociale);

                if ( tpeff==null){
                    livrePaiecalR = new LivreDePaie(contrat.getPersonnel().getMatricule(),contrat.getPersonnel().getNom()+" "+contrat.getPersonnel().getPrenom(), nbpart ,op, salaireBaseEff,sursalaireEff, contrat.getIndemniteLogement(),somAvance, somPretAlios,contrat,null,periodePaieActif,listIndemniteBrut,listIndemniteNonBrut,listRetenueMutuelle,listGainsNet,listRetenueSociale);
                }else{
                    livrePaiecalR = new LivreDePaie(contrat.getPersonnel().getMatricule(),contrat.getPersonnel().getNom()+" "+contrat.getPersonnel().getPrenom(),nbpart, op, salaireBaseEff,sursalaireEff, contrat.getIndemniteLogement(),somAvance, somPretAlios,contrat,tpeff,periodePaieActif,listIndemniteBrut,listIndemniteNonBrut,listRetenueMutuelle,listGainsNet,listRetenueSociale);
                }

            }else{

//                person  System.out.println("########################################### DATE D'ARRIVEE ###########################"+contrat.getPersonnel().getDateArrivee());
               int op1=(int) anneesAnciennete;
//                System.out.println("########################################### Anciennete ###########################"+op1);
//                System.out.println("########################################### Personnel ###########################"+person.toString());
               Float nbpart1=nbPart;
//                System.out.println("########################################### Personnel nbre de part  ########################### "+nbpart1);

                List<BulletinPaie> monbull=bulletinPaieRepository.findTop1ByContratPersonnelOrderByIdDesc(contrat);
                if(monbull.isEmpty()){} else{
                    if ( tpeff==null){
                        livrePaiecalR = new LivreDePaie(contrat.getPersonnel().getMatricule(),contrat.getPersonnel().getNom()+" "+contrat.getPersonnel().getPrenom(), nbpart1, op, salaireBaseEff,sursalaireEff, contrat.getIndemniteLogement(),somAvance, somPretAlios,contrat,null,periodePaieActif,listIndemniteBrut,listIndemniteNonBrut,listRetenueMutuelle,listGainsNet,listRetenueSociale);
                    }else{

                        livrePaiecalR = new LivreDePaie(contrat.getPersonnel().getMatricule(),contrat.getPersonnel().getNom()+" "+contrat.getPersonnel().getPrenom(),  nbpart1, op, salaireBaseEff,sursalaireEff, contrat.getIndemniteLogement(),somAvance, somPretAlios,contrat,tpeff,periodePaieActif,listIndemniteBrut,listIndemniteNonBrut,listRetenueMutuelle,listGainsNet,listRetenueSociale);

                    }

                }
            }
            livrePaiecalR.setNetRegulPayer(livrePaiecalR.getNetRegulPayer());
            livrePaiecalR.setPeriodePaie(periodePaieActif);
            livrePaiecalR.setAutreImposable(livrePaiecalR.getAutreIndemImposable());
            livrePaiecalR.setCMUPatronal(livrePaiecalR.getCMUPatronal());
            livrePaiecalR.setCMUSalarial(livrePaiecalR.getCMUPatronal());
            livrePaiecalR.setContratPersonnel(contrat);
            livrePaiecalR.setTotalBrut(livrePaiecalR.getBrutTotal());

            // 🔹 Reporter les jours/heures de présence saisis dans TempEffectif
            //    (sinon jourTravail / temptravail restent null dans le bulletin).
            if (tpeff != null) {
                if (tpeff.getJourspresence() != null) {
                    livrePaiecalR.setJourTravail(BigDecimal.valueOf(tpeff.getJourspresence()));
                }
                if (tpeff.getHeurspresence() != null) {
                    livrePaiecalR.setTemptravail(BigDecimal.valueOf(tpeff.getHeurspresence()));
                }
            }

            // 🔹 Bulletin
                etape = "construction du bulletin";
            BulletinPaie detailsBull = new BulletinPaie();
            detailsBull.setJourTravail(livrePaiecalR.getJourTravail());
            detailsBull.setTemptravail(livrePaiecalR.getTemptravail());
            detailsBull.setAnciennete(livrePaiecalR.getAnciennete());
            detailsBull.setSalairbase(livrePaiecalR.getSalaireBase());
            detailsBull.setSursalaire(livrePaiecalR.getSursalaire());
            detailsBull.setPrimeanciennete(livrePaiecalR.getPrimeAnciennete());
            detailsBull.setIndemnitelogement(livrePaiecalR.getIndemniteLogement());
            detailsBull.setAutreIndemImposable(livrePaiecalR.getAutreIndemImposable());
            detailsBull.setBrutImposable(livrePaiecalR.getBrutImposable());
            detailsBull.setBasecnps(livrePaiecalR.getBasecnps());
            detailsBull.setIts(livrePaiecalR.getIts());
            detailsBull.setIsPatronal(livrePaiecalR.getIs());
            detailsBull.setImpotSalaire(livrePaiecalR.getIs());
            detailsBull.setCn(livrePaiecalR.getCn());
            detailsBull.setIgr(livrePaiecalR.getIgr());
            detailsBull.setTotalretenuefiscal(livrePaiecalR.getTotalRetenueFiscale());
            detailsBull.setCnps(livrePaiecalR.getCnps());
            detailsBull.setAutreIndemImposable(livrePaiecalR.getAutreIndemImposable());
            detailsBull.setAutreImposable(livrePaiecalR.getAutreImposable());
            detailsBull.setCongeAc(false);

                etape = "temps de présence (N-1 / N-2)";
            if(bulletinpaiePrec==null){

                detailsBull.setTempsOfpresence(livrePaiecalR.getTempspresence());
                detailsBull.setMoisOfpresence(livrePaiecalR.getMoisdepresence());
                BulletinPaie	 bulletinpaiePrecLev2=bulletinPaieRepository.findByBulletinAndPersonnelCloture(contrat.getPersonnel().getId(), periodePaieActif.getId()-2L)
                        .stream().findFirst().orElse(null);
                if(bulletinpaiePrecLev2==null){}
                else{
                    if(bulletinpaiePrecLev2.getCongeAc()==true){
                        detailsBull.setTempsOfpresence(0);
                        detailsBull.setMoisOfpresence(0);
                    }

                }


            }else{

                if(bulletinpaiePrec.getCongeAc()==true){
                    detailsBull.setTempsOfpresence(0);
                    detailsBull.setMoisOfpresence(0);
                }else{
                    detailsBull.setTempsOfpresence(livrePaiecalR.getTempspresence());
                    detailsBull.setMoisOfpresence((livrePaiecalR.getMoisdepresence()));
                }
            }
            detailsBull.setNombrePart(nbPart);
            detailsBull.setAnciennete(op);
            detailsBull.setSalairbase(livrePaiecalR.getSalaireBase());
            detailsBull.setSursalaire(livrePaiecalR.getSursalaire());
            detailsBull.setIndemnitelogement(livrePaiecalR.getIndemniteLogement());
            detailsBull.setAvanceetacompte(somAvance);
            detailsBull.setPretaloes(somPretAlios);

            // 🔹 Cumul des bulletins précédents
                etape = "cumuls";
            List<BulletinPaie> bulletinsPers =
                    bulletinsParPersonnel.getOrDefault(person.getId(), Collections.emptyList());

            BigDecimal cumulIgr = bulletinsPers.stream()
                    .map(b -> safeBigDecimal(b.getIgr()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal cumulIts = bulletinsPers.stream()
                    .map(b -> safeBigDecimal(b.getIts()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal cumulCn = bulletinsPers.stream()
                    .map(b -> safeBigDecimal(b.getCn()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal cumulCnps = bulletinsPers.stream()
                    .map(b -> safeBigDecimal(b.getCnps()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal cumulNet = bulletinsPers.stream()
                    .map(b -> safeBigDecimal(b.getNetapayer()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            // 🔹 Ajouter le mois courant


            cumulIgr = cumulIgr.add(safeBigDecimal(livrePaiecalR.getIgr()));
            cumulIts = cumulIts.add(safeBigDecimal(livrePaiecalR.getIts()));
            cumulCn  = cumulCn.add(safeBigDecimal(livrePaiecalR.getCn()));
            cumulCnps = cumulCnps.add(safeBigDecimal(livrePaiecalR.getCnps()));
            cumulNet = cumulNet.add(safeBigDecimal(livrePaiecalR.getNetPayer()));
            BigDecimal cumulRetenuNet = safeSum(cumulIgr, cumulIts, cumulCn, cumulCnps);



                etape = "finalisation du bulletin";
            detailsBull.setCumulIgr(cumulIgr);
            detailsBull.setCumulIts(cumulIts);
            detailsBull.setCumulCn(cumulCn);
            detailsBull.setCumulCnpsSal(cumulCnps);
            detailsBull.setCumulSalaireNet(cumulNet);
            detailsBull.setCumulRetenueNet(cumulRetenuNet);
            detailsBull.setAvanceetacompte(livrePaiecalR.getAvceAcpte());
            detailsBull.setPretaloes(livrePaiecalR.getPretAlios());
            detailsBull.setCMUPatronal(livrePaiecalR.getCMUPatronal());
            detailsBull.setCMUSalarial(livrePaiecalR.getCMUSalarial());
            detailsBull.setCarec(livrePaiecalR.getCarec());
            detailsBull.setTotalretenue(livrePaiecalR.getTotalRetenue());
            detailsBull.setIndemniteRepresentation(livrePaiecalR.getIndemniteRepresentation());
            detailsBull.setIndemniteTransport(livrePaiecalR.getIndemniteTransport());
            detailsBull.setAutreNonImposable(livrePaiecalR.getAutreNonImposable());
            detailsBull.setBrutNonImposable(livrePaiecalR.getBrutNonImposable());
            detailsBull.setIndemniteRespons(livrePaiecalR.getIndemniteResponsabilte());
            detailsBull.setIndemniteTransportImp(livrePaiecalR.getIndemniteTransportImp());
            detailsBull.setRegularisation(livrePaiecalR.getRegularisation());
            detailsBull.setAutrePrelevement(livrePaiecalR.getAutrePrelevment());
            detailsBull.setNetapayer(livrePaiecalR.getNetPayer());
            detailsBull.setNetRegulPayer(livrePaiecalR.getNetRegulPayer());
            detailsBull.setTotalbrut(livrePaiecalR.getTotalBrut());
            detailsBull.setImpotSalaire(livrePaiecalR.getIs());
            detailsBull.setTa(livrePaiecalR.getTa());
            detailsBull.setJourTravail(livrePaiecalR.getJourTravail());
            detailsBull.setTemptravail(livrePaiecalR.getTemptravail());
            detailsBull.setFpc(livrePaiecalR.getFpc());
            detailsBull.setFpcregul(livrePaiecalR.getFpcregul());
            detailsBull.setPrestationFamiliale(livrePaiecalR.getPrestationFamiliale());
            detailsBull.setAccidentTravail(livrePaiecalR.getAccidentTravail());
            detailsBull.setRetraite(livrePaiecalR.getRetraite());
            detailsBull.setTotalpatronal(livrePaiecalR.getTotalPatronal());
            detailsBull.setTotalmassesalarial(livrePaiecalR.getTotalMasseSalariale());
            detailsBull.setRetenueSociiale(livrePaiecalR.getRetenueSociiale());
            detailsBull.setListIndemniteBrut(listIndemniteBrut);
            detailsBull.setListIndemniteNonImp(listIndemniteNonBrut);
            detailsBull.setListRetenueSociale(listRetenueSociale);
            detailsBull.setListRetenueMutuellt(listRetenueMutuelle);
            detailsBull.setListGainsNet(listGainsNet);
            detailsBull.setTotalbrut(livrePaiecalR.getTotalBrut());
            detailsBull.setCalculer(true);
            detailsBull.setCloture(false);
            detailsBull.setPeriodePaie(livrePaiecalR.getPeriodePaie());
            detailsBull.setContratPersonnel(livrePaiecalR.getContratPersonnel());
            detailsBull.setJourTravail(livrePaiecalR.getJourTravail());
            livrePaiecalR.setBullpaie(detailsBull);
            livrePaiecalR.setBullpaie(detailsBull);
            //monechel=echelonnementRepository.findById(monEchelonnment.get(k).getId()).orElseThrow(() -> new EntityNotFoundException("monEchelonnment not found for id " + monEchelonnment.get(finalK1).getId()));
            //monechel.setPaye(true);
            //monechel=echelonnementRepository.save(monechel);
           // livrePaie = livrePaiecalR;
            livredepaieList.add(livrePaiecalR);

        } catch (Exception ex) {
            Erreur goerreur=new Erreur();
            String message = String.format("Matricule %s (%s %s, id=%d), étape [%s] : %s",
                    person.getMatricule(), person.getNom(), person.getPrenom(),
                    personnelId, etape, ex.toString());
            goerreur.setMessage(message);
            goerreur.setCode(200);
            logger.error(message, ex);
            erreurs.add(goerreur);
        }
    }

        if (!simulation) {
            if (idsPersonnel == null) {
                persistGeneratedBulletins(idPeriode, livredepaieList);
            } else {
                persistGeneratedBulletinsSelection(idPeriode, livredepaieList);
            }
        }
        // 8️⃣ Récapitulatif des erreurs
        if (!erreurs.isEmpty()) {
            logger.warn("⚠️ {} contrat(s) en erreur sur {} :\n{}",
                    erreurs.size(), total, String.join("\n", erreurs.toString()));
        }
        livreDEPaieList.setErrors(erreurs);
        // 8️⃣ Pagination
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), livredepaieList.size());
        Page<LivreDePaie> pageResult = new PageImpl<>(livredepaieList.subList(start, end), pageable, livredepaieList.size());

        livreDEPaieList.setRows(pageResult.getContent());
        livreDEPaieList.setTotal(pageResult.getTotalElements());

        long endTime = System.currentTimeMillis();
        logger.info("✅ GÉNÉRATION TERMINÉE EN {} secondes", (endTime - startTime) / 1000.0);

        return livreDEPaieList;
    }

    @Override
    public LivreDePaieSpecialeDTO genererOptimiseEmployeeMois1(Pageable pageable, Long idPeriode) {
        logger.info(">>>>> DÉBUT DE GÉNÉRATION DU BULLETIN [PÉRIODE : {}]", idPeriode);
        long startTime = System.currentTimeMillis();

        LivreDePaieSpecialeDTO livreDEPaieList = new LivreDePaieSpecialeDTO();
        livreDePaieSpeciales = new ArrayList<LivreDePaieSpeciale>();

        // 1️⃣ Précharger la période
        PeriodePaie periodePaieActif = periodePaieRepository.findById(idPeriode)
                .orElseThrow(() -> new EntityNotFoundException("PériodePaie not found: " + idPeriode));

        // 2️⃣ Précharger tout le Personnel standart actif
        List<Employee> personnelList = employeeRepository.findByActifOrderByNomCompletAsc(true);

        // 3️⃣ Précharger tous les contrats actifs
        List<SpecialContract> contrats = specialContractRepository.findByActifTrue();
        Map<Long, SpecialContract> contratParPersonnel = contrats.stream()
                .collect(Collectors.toMap(c -> c.getEmployee().getId(), c -> c));

        // 4️⃣ Précharger les primes
//        List<PrimePersonnel> primes = primePersonnelRepository.findByPeriodePaieId(idPeriode);
//        Map<Long, List<PrimePersonnel>> primesParPersonnel = primes.stream()
//                .collect(Collectors.groupingBy(p -> p.getContratPersonnel().getPersonnel().getId()));

        // 5️⃣ Précharger les echelonnements
        List<Echelonnement> echelonnements = echelonnementRepository.findByPeriodePaieId(idPeriode);
        Map<Long, List<Echelonnement>> echelParPersonnel = echelonnements.stream()
                .filter(e -> e.getPretPersonnel() != null
                        && e.getPretPersonnel().getEmployee() != null)
                .collect(Collectors.groupingBy(
                        e -> e.getPretPersonnel().getEmployee().getId()
                ));
//        Map<Long, List<Echelonnement>> echelParPersonnel = echelonnements.stream()
//                .collect(Collectors.groupingBy(e -> e.getPretPersonnel().getEmployee().getId()));





        // 7️⃣ Précharger les temps effectifs
        List<TempEffectif> allTempEffectif = tempeffectifRepository.findByPeriodePaieId(idPeriode);
        Map<Long, TempEffectif> tempEffectifParPersonnel = allTempEffectif.stream()
                .filter(t -> t.getEmployee() != null)
                .collect(Collectors.toMap(
                        t -> t.getEmployee().getId(),
                        t -> t
                ));
//        Map<Long, TempEffectif> tempEffectifParPersonnel = allTempEffectif.stream()
//                .collect(Collectors.toMap(t -> t.getEmployee().getId(), t -> t));



        for (Employee person : personnelList) {

            SpecialContract contrat = contratParPersonnel.get(person.getId());
            if (contrat == null) continue;

            LivreDePaieSpeciale livrePaie = new LivreDePaieSpeciale();


            // 🔹 Echelonnements
            List<Echelonnement> echelsPers = echelParPersonnel.getOrDefault(person.getId(), Collections.emptyList());
            BigDecimal somAvance = BigDecimal.ZERO;
            BigDecimal somPretAlios = BigDecimal.ZERO;

            // Marquer les échelonnements comme payés directement en mémoire
            for (Echelonnement e : echelsPers) {
                long pretId = e.getPretPersonnel().getPret().getId();
                if (pretId == 2L) { // AVANCE
                    somAvance.add(e.getMontant());
                    e.setPaye(true);
                } else if (pretId == 1L || pretId == 3L) { // PRET ALOES
                    somPretAlios.add( e.getMontant());
                    e.setPaye(true);
                }
            }
            if (!echelsPers.isEmpty()) {
                echelonnementRepository.saveAll(echelsPers);
            }
            int countbull=0;
            countbull=bulletinPaieRepository.findNbrebulletinTrueCount(contrat.getId());
            TempEffectif tpeff=tempEffectifParPersonnel.get(person.getId());


            BulletinSpeciale	 bulletinpaiePrec=new BulletinSpeciale();
            //  bulletinpaiePrec=bulletinPaieRepository.findByBulletinAndPersonnelCloture(contrat.getEmployee().getId(), periodePaieActif.getId()-1L);

            LivreDePaieSpeciale livrePaiecalR = new LivreDePaieSpeciale();



            // Float nbpart=calculNbrepart(person.getNombrEnfant(),person);

            //  livrePaiecalR = new LivreDePaieSpeciale(contrat.getEmployee().getMatricule(),contrat.getEmployee().getNomComplet(),somAvance,somPretAlios,contrat,tpeff,periodePaieActif);

            if ( tpeff==null){
                livrePaiecalR = new LivreDePaieSpeciale(contrat.getEmployee().getMatricule(),contrat.getEmployee().getNomComplet(),somAvance,somPretAlios,contrat,null,periodePaieActif);
            }else{
                livrePaiecalR = new LivreDePaieSpeciale(contrat.getEmployee().getMatricule(),contrat.getEmployee().getNomComplet(),somAvance,somPretAlios,contrat,tpeff,periodePaieActif);
            }


            livrePaiecalR.setPeriodePaie(periodePaieActif);

            livrePaiecalR.setContratPersonnel(contrat);
            livrePaiecalR.setJourTravail(livrePaiecalR.getJourTravail());
            livrePaiecalR.setTemptravail(livrePaiecalR.getTemptravail());

            // 🔹 Bulletin
            BulletinSpeciale detailsBull = new BulletinSpeciale();
            detailsBull= toBulletinSpeciale(livrePaiecalR);
//            detailsBull.setJourTravail(livrePaiecalR.getJourTravail());
//            detailsBull.setTemptravail(livrePaiecalR.getTemptravail());
//
//
//
//            detailsBull.setAvceAcpte(somAvance);
//            detailsBull.setPretAlios(somPretAlios);

            // 🔹 Cumul des bulletins précédents
            //List<BulletinSpeciale> bulletinsPers = bulletinsParPersonnel.getOrDefault(person.getId(), Collections.emptyList());

            //   BigDecimal cumulNet = bulletinsPers.stream().mapToBigDecimal(b -> safeBigDecimal(b.getNetPayer())).sum();

            // 🔹 Ajouter le mois courant


            //   cumulNet += safeBigDecimal(livrePaiecalR.getNetPayer());

//            detailsBull.setMatricule(livrePaiecalR.getMatricule());
//            detailsBull.setNomPrenom(livrePaiecalR.getNomPrenom());
//            detailsBull.setRegularisation(livrePaiecalR.getRegularisation());
//
//            detailsBull.setNetPayer(livrePaiecalR.getNetPayer());
//
//            detailsBull.setJourTravail(livrePaiecalR.getJourTravail());
//            detailsBull.setTemptravail(livrePaiecalR.getTemptravail());

            detailsBull.setCalculer(true);
            detailsBull.setCloture(false);
            detailsBull.setPeriodePaie(livrePaiecalR.getPeriodePaie());
            detailsBull.setSpecialContract(livrePaiecalR.getContratPersonnel());
//            detailsBull.setJourTravail(livrePaiecalR.getJourTravail());
//            livrePaiecalR.setBulletinSpeciale(detailsBull);
            // livrePaie.setBulletinSpeciale(detailsBull);
            //monechel=echelonnementRepository.findById(monEchelonnment.get(k).getId()).orElseThrow(() -> new EntityNotFoundException("monEchelonnment not found for id " + monEchelonnment.get(finalK1).getId()));
            //monechel.setPaye(true);
            //monechel=echelonnementRepository.save(monechel);
            livrePaie = livrePaiecalR;
            livrePaie.setBulletinSpeciale(detailsBull);
            livreDePaieSpeciales.add(livrePaie);
        }

        // 8️⃣ Pagination
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), livreDePaieSpeciales.size());
        Page<LivreDePaieSpeciale> pageResult = new PageImpl<>(livreDePaieSpeciales.subList(start, end), pageable, livreDePaieSpeciales.size());

        livreDEPaieList.setRows(pageResult.getContent());
        livreDEPaieList.setTotal(pageResult.getTotalElements());

        long endTime = System.currentTimeMillis();
        logger.info("✅ GÉNÉRATION TERMINÉE EN {} secondes", (endTime - startTime) / 1000.0);

        return livreDEPaieList;


    }





   /* @Transactional
    public LivreDePaieDTOV2 genererOptimiseMoisVersion2(Pageable pageable, Long idPeriode) {

        long start = System.currentTimeMillis();

        LivreDePaieDTOV2 dto = new LivreDePaieDTOV2();
        livredepaieListV2 = new ArrayList<>();

        PeriodePaie periode = periodePaieRepository.findById(idPeriode)
                .orElseThrow(() -> new EntityNotFoundException("Période introuvable"));

        // 🔹 Personnel actif
        List<Personnel> personnelList =
                personnelRepository.findByStatutAndRetraitEffectOrderByNomAsc(true, false);

        // 🔹 Contrats
        Map<Long, ContratPersonnel> contratParPersonnel =
                contratPersonnelRepository.findByStatutTrue()
                        .stream()
                        .collect(Collectors.toMap(
                                c -> c.getPersonnel().getId(),
                                c -> c
                        ));

        // 🔹 Primes
        Map<Long, List<PrimePersonnel>> primesParPersonnel =
                primePersonnelRepository.findByPeriodePaieId(idPeriode)
                        .stream()
                        .collect(Collectors.groupingBy(
                                p -> p.getContratPersonnel().getPersonnel().getId()
                        ));

        // 🔹 Échelonnements (prêts / avances)
        Map<Long, List<Echelonnement>> echelsParPersonnel =
                echelonnementRepository.findByPeriodePaieId(idPeriode)
                        .stream()
                        .collect(Collectors.groupingBy(
                                e -> e.getPretPersonnel().getPersonnel().getId()
                        ));

        // 🔹 Temps effectif
        Map<Long, TempEffectif> tempEffectifParPersonnel =
                tempeffectifRepository.findByPeriodePaieId(idPeriode)
                        .stream()
                        .collect(Collectors.toMap(
                                t -> t.getPersonnel().getId(),
                                t -> t
                        ));

        // 🔹 Congés
        Map<Long, PlanningConge> planningParContrat =
                planningCongeRepository.findByStatutTrue()
                        .stream()
                        .collect(Collectors.toMap(
                                p -> p.getContratPersonnel().getId(),
                                p -> p
                        ));

        // 🔹 Bulletins précédents (CUMUL)
        Map<Long, List<BulletinPaie>> bulletinsParPersonnel =
                bulletinPaieRepository.findByPeriodePaieBefore(periode)
                        .stream()
                        .collect(Collectors.groupingBy(
                                b -> b.getContratPersonnel().getId()
                        ));

        // ================== BOUCLE PAIE ==================
        for (Personnel person : personnelList) {

            ContratPersonnel contrat = contratParPersonnel.get(person.getId());
            if (contrat == null) continue;

            LivreDePaieV2 livre = construireLivreDePaie(
                    person,
                    contrat,
                    periode,
                    primesParPersonnel.getOrDefault(person.getId(), Collections.emptyList()),
                    echelsParPersonnel.getOrDefault(person.getId(), Collections.emptyList()),
                    tempEffectifParPersonnel.get(person.getId()),
                    planningParContrat.get(contrat.getId()),
                    bulletinsParPersonnel.getOrDefault(person.getId(), Collections.emptyList())
            );
            livre.setBullpaie(chargerBulletinDepuisLivre(livre));
            livredepaieListV2.add(livre);
        }

        // 🔹 Pagination
        int startRow = (int) pageable.getOffset();
        int endRow = Math.min(startRow + pageable.getPageSize(), livredepaieListV2.size());
        Page<LivreDePaieV2> page =
                new PageImpl<>(livredepaieListV2.subList(startRow, endRow), pageable, livredepaieListV2.size());

        dto.setRows(page.getContent());
        dto.setTotal(page.getTotalElements());
        dto.setResult("success");
        logger.info("Paie générée en {} ms", System.currentTimeMillis() - start);
        return dto;
    }
*/


//    private LivreDePaieV2 construireLivreDePaie(
//            Personnel person,
//            ContratPersonnel contrat,
//            PeriodePaie periode,
//            List<PrimePersonnel> primesPers,
//            List<Echelonnement> echelsPers,
//            TempEffectif tpeff,
//            PlanningConge plconge,
//            List<BulletinPaie> bulletinsPrec) {
//
//        LivreDePaieV2 livre = new LivreDePaieV2();
//        final int JOURS_OUVRABLES_MOIS = 30;
//        livre.setMatricule(person.getMatricule());
//        livre.setNomPrenom(person.getNom() + " " + person.getPrenom());
//        livre.setPeriodePaie(periode);
//        livre.setContratPersonnel(contrat);
//
//        // ================== ANCIENNETÉ ==================
//        int anciennete = (int) ChronoUnit.YEARS.between(
//                person.getDateArrivee().toInstant().atZone(ZoneId.systemDefault()).toLocalDate(),
//                LocalDate.now()
//        ) + contrat.getAncienneteInitial();
//        livre.setAnciennete(Math.max(0, anciennete));
//
//        // ================== NOMBRE DE PARTS ==================
//        livre.setNombrePart(calculNbrepart(person.getNombrEnfant(), person));
//
//        // ================== TEMPS EFFECTIF ==================
//        //int joursPresence = tpeff != null ?  tpeff.getJourspresence() : JOURS_OUVRABLES_MOIS;
//        int joursPresence = tpeff != null ? (int) Math.ceil(tpeff.getJourspresence()) : JOURS_OUVRABLES_MOIS;
//        livre.setJourTravail(joursPresence);
//        livre.setTemptravail(joursPresence);
//
//        livre.setMoisdepresence(
//                ProvisionConge.calculerTempsPresence(
//                        person.getDateRetourcge(),
//                        periode.getDatefin()
//                )
//        );
//
//        // ================== SALAIRE DE BASE PRORATISÉ ==================
//        BigDecimal salaireCategorie = Optional.ofNullable(contrat.getCategorie())
//                .map(c -> c.getSalaireDeBase())
//                .orElse(BigDecimal.ZERO);
//
////        if (salaireCategorie <= 0) {
////            throw new IllegalStateException(
////                    "Salaire de base non défini pour le contrat : " + contrat.getId()
////            );
////        }
//
//        BigDecimal salaireBase = Math.ceil(
//                salaireCategorie * joursPresence / JOURS_OUVRABLES_MOIS
//        );
//
//        livre.setSalaireBase(salaireBase);
//        BigDecimal sursalaire = Optional.ofNullable(contrat.getSursalaire()).orElse(BigDecimal.ZERO);
//
//        BigDecimal sarsalaire = Math.ceil(
//                sursalaire * joursPresence / JOURS_OUVRABLES_MOIS
//        );
//
//        livre.setSurSalaire(sarsalaire);
//
//        BigDecimal transport = Optional.ofNullable(contrat.getIndemniteTransport()).orElse(BigDecimal.ZERO);
//
//        BigDecimal transportImposable = Math.ceil(
//                transport * joursPresence / JOURS_OUVRABLES_MOIS
//        );
//
//        livre.setIndemniteTransportImposable(transportImposable);
//
//
//        livre.setPrimeAnciennete(salaireBase*livre.getAnciennete()/100);
//        // ================== PRIMES ==================
//        classerPrimes(primesPers, livre);
//
//        // ================== PRÊTS / AVANCES ==================
//        BigDecimal somAvance = BigDecimal.ZERO;
//        BigDecimal somPretAlios = BigDecimal.ZERO;
//        for (Echelonnement e : echelsPers) {
//            long pretId = e.getPretPersonnel().getPret().getId();
//            if (pretId == 2L) { // AVANCE
//                somAvance += e.getMontant();
//                e.setPaye(true);
//            } else if (pretId == 1L || pretId == 3L) { // PRET ALOES
//                somPretAlios += e.getMontant();
//                e.setPaye(true);
//            }
//        }
//        livre.setAvance(somAvance);
//        livre.setPretAlios(somPretAlios);
//        // calculerEchelonnements(echelsPers, livre);
//
//        // ================== BRUT & RETENUES ==================
//        BigDecimal brutImposable = calculerBrutImposable(livre);
//        BigDecimal totalRetenue = calculerTotalRetenue(livre);
//
//        livre.setBrutImposable(brutImposable);
//        livre.setBrutNonImposable(calculerBrutNonImposable(livre) );
//
//        livre.setTotalRetenue(totalRetenue);
//
//        // ================== TYPE EMPLOYÉ ==================
//        boolean estSalarie = Boolean.TRUE.equals(contrat.getPersonnel().getCarec());
//
//        if (estSalarie) {
//            calculerChargesSalariales(livre);
//            calculerChargesPatronales(livre);
//        } else {
//            annulerCharges(livre);
//        }
//
//        // ================== NET À PAYER ==================
//        BigDecimal regularisation = BigDecimal.ZERO;
//        livre.setNetPayer(Math.ceil(
//                brutImposable
//                        + sommeIndemnites(livre)
//                        + regularisation
//                        - totalRetenue
//        ));
//
//        // ================== CUMUL ==================
//        calculerCumuls(bulletinsPrec, livre,livre.getPeriodePaie().getDatefin().getYear());
//
//        // ================== MASSE SALARIALE ==================
//        livre.setTotalMasseSalariale(Math.ceil(
//                brutImposable + sommeIndemnites(livre) + livre.getTotalPatronal()
//        ));
//
//        return livre;
//    }


//    private BulletinPaie chargerBulletinDepuisLivre(
//            LivreDePaieV2 livre
//    ) {
//
//        BulletinPaie bull = new BulletinPaie();
//
//        // 🔹 Cumuls annuels (année civile uniquement)
//        bull.setCumulIgr(livre.getCumulIgr());
//        bull.setCumulIts(livre.getCumulIts());
//        bull.setCumulCn(livre.getCumulCn());
//        bull.setCumulCnpsSal(livre.getCumulCnpsSalariale());
//        bull.setCumulSalaireNet(livre.getCumulSalaireNet());
//        bull.setCumulRetenueNet(bull.getCumulIts() + bull.getCumulCnpsSal());
//
//        // 🔹 Avances & prêts
//        bull.setAvanceetacompte(livre.getAvance());
//        bull.setPretaloes(livre.getPretAlios());
//
//        // 🔹 Indemnités
//        bull.setIndemniteRepresentation(livre.getIndemniteRepresentation());
//        bull.setIndemniteTransport(livre.getIndemniteTransport());
//        bull.setIndemniteTransportImp(livre.getIndemniteTransportImposable());
//        bull.setIndemniteRespons(livre.getIndemniteResponsabilite());
//        bull.setAutreNonImposable(livre.getAutreNonImposable());
//        bull.setBrutNonImposable(livre.getBrutNonImposable());
//        bull.setRegularisation(livre.getRegularisation());
//        bull.setSalairbase(livre.getSalaireBase());
//        bull.setSursalaire(livre.getSurSalaire());
//        bull.setPrimeanciennete(livre.getPrimeAnciennete());
//        bull.setIndemnitelogement(livre.getIndemniteLogement());
//        bull.setIndemniteRepresentation(livre.getIndemniteRepresentation());
//        bull.setAutreIndemImposable(livre.getAutreIndemImposable());
//        bull.setBrutImposable(livre.getBrutImposable());
//        // 🔹 Bruts / nets
//        bull.setTotalbrut(livre.getTotalBrut());
//        bull.setTotalretenue(livre.getTotalRetenue());
//        bull.setNetapayer(livre.getNetPayer());
//
//        // 🔹 Charges salariales
//        bull.setImpotSalaire(livre.getIs());
//        bull.setIts(livre.getIts());
//        bull.setTotalretenuefiscal(livre.getTotalRetenueFiscale());
//        bull.setBasecnps(livre.getBaseCnps());
//        bull.setRetenueSociiale(livre.getRetenueSociiale());
//        bull.setCnps(livre.getCnpsSalariale());
//        bull.setTotalretenue(livre.getTotalRetenue());
//        // 🔹 Charges patronales
//        bull.setTa(livre.getTa());
//        bull.setFpc(livre.getFpc());
//        bull.setFpcregul(livre.getFpcregul());
//        bull.setPrestationFamiliale(livre.getPrestationFamiliale());
//        bull.setAccidentTravail(livre.getAccidentTravail());
//        bull.setRetraite(livre.getRetraite());
//        bull.setTotalpatronal(livre.getTotalPatronal());
//        bull.setTotalmassesalarial(livre.getTotalMasseSalariale());
//
//        // 🔹 Temps de travail
////        bull.setJourTravail(livre.getJourTravail());
////        bull.setTemptravail(livre.getTemptravail());
//
//        // 🔹 CAREC / CMU (sécurisé)
//        bull.setCarec(livre.getCarec());
////        bull.setCMUPatronal(livre.getCarec() ? livre.getCMUPatronal() : BigDecimal.ZERO);
////        bull.setCMUSalarial(livre.getCarec() ? livre.getCMUSalarial() : BigDecimal.ZERO);
//
//        // 🔹 Métadonnées
//        bull.setCalculer(true);
//        bull.setCloture(false);
//        bull.setPeriodePaie(livre.getPeriodePaie());
//        bull.setContratPersonnel(livre.getContratPersonnel());
//
//        // 🔹 Liaison bidirectionnelle
//        livre.setBullpaie(bull);
//
//        return bull;
//    }
//
//    private void annulerCharges(LivreDePaieV2 livre) {
//
//        livre.setTotalRetenue(BigDecimal.ZERO);
//        //livre.setTotalEchelonnement(BigDecimal.ZERO);
//        livre.setTotalPatronal(BigDecimal.ZERO);
//        livre.setNetPayer(0);
//    }
//    private void calculerChargesPatronales(LivreDePaieV2 livre) {
//
//        BigDecimal base = livre.getBrutImposable();
//
//        livre.setTa(Math.ceil(base * 0.4 / 100));
//        livre.setFpc(Math.ceil(base * 0.6 / 100));
//        livre.setRetraite(Math.ceil(base * 7.7 / 100));
//
//        livre.setTotalPatronal(
//                livre.getTa()
//                        + livre.getFpc()
//                        + livre.getRetraite()
//                        + livre.getPrestationFamiliale()
//                        + livre.getAccidentTravail()
//        );
//    }
//    private void calculerChargesSalariales(LivreDePaieV2 livre) {
//
//        BigDecimal base = livre.getBrutImposable(); // ⚠️ UNIQUEMENT imposable
//
//        livre.setCnpsSalariale(Math.ceil(calculCNPS(base)));
//        BigDecimal ricf = getRICF(livre.getNombrePart());
//        BigDecimal itsbrut =Math.ceil(calculerITS(base,true));
//        livre.setIts(Math.max(0, itsbrut - ricf / 12));
//
//    }
//    private BigDecimal calculerBrutNonImposable(LivreDePaieV2 livre) {
//
//        BigDecimal total = 0;
//
//        for (PrimePersonnel p : livre.getIndemniteNonBrut()) {
//            total += safeBigDecimal(p.getMontant());
//        }
//        return Math.ceil(total);
//
//    }
    private void classerPrimes(List<PrimePersonnel> primes, LivreDePaieV2 livre) {

        List<PrimePersonnel> brut = new ArrayList<>();
        List<PrimePersonnel> nonBrut = new ArrayList<>();
        List<PrimePersonnel> retenue = new ArrayList<>();
        List<PrimePersonnel> gainsNet = new ArrayList<>();

        for (PrimePersonnel p : primes) {
            switch (p.getPrime().getEtatImposition()) {
                case 1 -> brut.add(p);
                case 2 -> nonBrut.add(p);
                case 3 -> { brut.add(p); nonBrut.add(p); }
                case 4 -> retenue.add(p);
                case 5 -> gainsNet.add(p);
            }
        }

        livre.setIndemniteBrut(brut);
        livre.setIndemniteNonBrut(nonBrut);
        livre.setRetenueMutuelle(retenue);
        livre.setGainsNet(gainsNet);
    }
    //    private BigDecimal calculerBrutImposable(LivreDePaieV2 livre) {
//        return livre.getSalaireBase()
//                + sommePrimes(livre.getIndemniteBrut());
//    }
//    private BigDecimal calculerBrutImposable(LivreDePaieV2 livre) {
//
//        BigDecimal brut = BigDecimal.ZERO;
//
//        // Salaire de base
//        brut += livre.getSalaireBase();
//
//        // Sur-salaire
//        brut += livre.getSurSalaire();
//
//        // Indemnité logement
//        brut += livre.getIndemniteLogement();
//        // Indemnité de representation
//        brut += livre.getIndemniteRepresentation();
//
//        // Indemnité de representation
//        brut += livre.getIndemniteTransportImposable();
//        // Indemnités brutes
//        if (livre.getIndemniteBrut() != null) {
//            brut += livre.getIndemniteBrut()
//                    .stream()
//                    .mapToBigDecimal(PrimePersonnel::getMontant)
//                    .sum();
//        }
//
//        return Math.ceil(brut);
//    }
//    private BigDecimal calculerTotalRetenue(LivreDePaieV2 livre) {
//        return safeBigDecimal(livre.getIts())
//                + safeBigDecimal(livre.getCnpsSalariale())
//                + sommePrimes(livre.getRetenueMutuelle());
//    }
//    private BigDecimal sommeIndemnites(LivreDePaieV2 livre) {
//        return sommePrimes(livre.getIndemniteNonBrut())
//                + sommePrimes(livre.getGainsNet());
//    }

//    private void calculerCumuls(List<BulletinPaie> prec, LivreDePaieV2 livre) {
//
//        BigDecimal cumulNet = prec.stream().mapToBigDecimal(b -> safeBigDecimal(b.getNetapayer())).sum();
//        cumulNet += safeBigDecimal(livre.getNetPayer());
//
//        livre.setCumulNet(cumulNet);
//    }
//    private void calculerCumuls(List<BulletinPaie> prec, LivreDePaieV2 livre) {
//
//        BigDecimal cumulNet = BigDecimal.ZERO;
//        BigDecimal cumulIts = BigDecimal.ZERO;
//        BigDecimal cumulCnpsSalariale = BigDecimal.ZERO;
//        BigDecimal cumulBrutImposable = BigDecimal.ZERO;
//        BigDecimal cumulCnpsPatronale= BigDecimal.ZERO;
//
//        List<BulletinPaie> bulletinsAnnee = tousLesBulletins.stream()
//                .filter(b -> b.getDatePaie() != null)
//                .filter(b -> b.getDatePaie().getYear() == anneeCourante)
//                .collect(Collectors.toList());
//
//        if (prec != null && !prec.isEmpty()) {
//
//            cumulNet = prec.stream()
//                    .mapToBigDecimal(b -> safeBigDecimal(b.getNetapayer()))
//                    .sum();
//
//            cumulIts = prec.stream()
//                    .mapToBigDecimal(b -> safeBigDecimal(b.getIts()))
//                    .sum();
//
//            cumulCnpsSalariale = prec.stream()
//                    .mapToBigDecimal(b -> safeBigDecimal(b.getCnps()))
//                    .sum();
//
//            cumulBrutImposable = prec.stream()
//                    .mapToBigDecimal(b -> safeBigDecimal(b.getBrutImposable()))
//                    .sum();
//
//            cumulCnpsPatronale = prec.stream()
//                    .mapToBigDecimal(b -> safeBigDecimal(b.getCnps()))
//                    .sum();
//
//
//        }
//
//        // 🔹 Ajouter le mois courant
//        cumulNet += safeBigDecimal(livre.getNetPayer());
//        cumulIts += safeBigDecimal(livre.getIts());
//        cumulCnpsSalariale += safeBigDecimal(livre.getCnpsSalariale());
//        cumulBrutImposable+= safeBigDecimal(livre.getBrutImposable());
//        // 🔹 Affectation au livre
//        livre.setCumulNet(cumulNet);
//        livre.setCumulIts(cumulIts);
//        livre.setCumulCnpsSalariale(cumulCnpsSalariale);
//        livre.setCumulCnpsPatronale();
//        livre.setCumulBrutImposable();
//    }

//    private void calculerCumuls(
//            List<BulletinPaie> tousLesBulletins,
//            LivreDePaieV2 livre,
//            int anneeCourante
//    ) {
//
//        BigDecimal cumulNet = BigDecimal.ZERO;
//        BigDecimal cumulIts = BigDecimal.ZERO;
//        BigDecimal cumulCnpsSalariale = BigDecimal.ZERO;
//
//        List<BulletinPaie> bulletinsAnnee = tousLesBulletins.stream()
//                .filter(b -> b.getCloture() == true)
//                .filter(b -> b.getPeriodePaie().getDatefin().getYear() == anneeCourante)
//                .collect(Collectors.toList());
//
//        cumulNet = bulletinsAnnee.stream()
//                .mapToBigDecimal(b -> safeBigDecimal(b.getNetapayer()))
//                .sum();
//
//        cumulIts = bulletinsAnnee.stream()
//                .mapToBigDecimal(b -> safeBigDecimal(b.getIts()))
//                .sum();
//
//        cumulCnpsSalariale = bulletinsAnnee.stream()
//                .mapToBigDecimal(b -> safeBigDecimal(b.getCnps()))
//                .sum();
//
//        // 🔹 Ajouter le bulletin courant
//        cumulNet += safeBigDecimal(livre.getNetPayer());
//        cumulIts += safeBigDecimal(livre.getIts());
//        cumulCnpsSalariale += safeBigDecimal(livre.getCnpsSalariale());
//
//        livre.setCumulNet(cumulNet);
//        livre.setCumulIts(cumulIts);
//        livre.setCumulCnpsSalariale(cumulCnpsSalariale);
//    }
//
//
//    private BigDecimal sommePrimes(List<PrimePersonnel> primes) {
//
//        if (primes == null || primes.isEmpty()) {
//            return BigDecimal.ZERO;
//        }
//
//        BigDecimal total = BigDecimal.ZERO;
//
//        for (PrimePersonnel pp : primes) {
//
//            if (pp == null || pp.getMontant() == null) continue;
//
//            BigDecimal montant = pp.getMontant();
//            BigDecimal valeur = pp.getValeur() != null ? pp.getValeur() : 1D;
//
//            // 🔹 Prime avec taux (%)
//            if (pp.getPrime() != null && pp.getPrime().getTaux() != null) {
//                total += valeur * (montant + (montant * pp.getPrime().getTaux() / 100));
//            }
//
//            // 🔹 Prime avec plafond exonéré
//            else if (pp.getPrime() != null && pp.getPrime().getMtExedent() != null) {
//                total += Math.max(0, montant - pp.getPrime().getMtExedent());
//            }
//
//            // 🔹 Prime simple
//            else {
//                total += valeur * montant;
//            }
//        }
//
//        return Math.ceil(total);
//    }



    public int countnbreJrdu(Date dateRetourDernierConge, Date dateDepartConge, ContratPersonnel Contratp) {
        // TODO Auto-generated method stub

        int tps=ProvisionConge.calculerTempsPresence(dateRetourDernierConge,dateDepartConge);
        int rf=(int) (tps*2.2*1.25);
        // 🔹 Ancienneté
        long anneesAnciennete = ChronoUnit.YEARS.between(
                Contratp.getPersonnel().getDateArrivee().toInstant().atZone(ZoneId.systemDefault()).toLocalDate(),
                LocalDate.now()
        );
        int anciennete = (int) (anneesAnciennete + Contratp.getAncienneteInitial());
        int anc = anciennete < 2 ? 0 : Math.min(anciennete, 25);
        int jourSuppAnc=0; int jourSuppDam = 0;int jourSuppMed = 0;

        BigDecimal ancSafe = BigDecimal.valueOf(anc) ;

        if (ancSafe.compareTo(BigDecimal.valueOf(5)) > 0 &&
                ancSafe.compareTo(BigDecimal.valueOf(10)) <= 0) {

            jourSuppAnc = 1;

        } else if (ancSafe.compareTo(BigDecimal.valueOf(10)) > 0 &&
                ancSafe.compareTo(BigDecimal.valueOf(15)) <= 0) {

            jourSuppAnc = 2;

        } else if (ancSafe.compareTo(BigDecimal.valueOf(15)) > 0 &&
                ancSafe.compareTo(BigDecimal.valueOf(20)) <= 0) {

            jourSuppAnc = 3;

        } else if (ancSafe.compareTo(BigDecimal.valueOf(20)) > 0 &&
                ancSafe.compareTo(BigDecimal.valueOf(25)) <= 0) {

            jourSuppAnc = 5;

        } else if (ancSafe.compareTo(BigDecimal.valueOf(25)) > 0 &&
                ancSafe.compareTo(BigDecimal.valueOf(30)) <= 0) {

            jourSuppAnc = 7;

        } else if (ancSafe.compareTo(BigDecimal.valueOf(30)) > 0) {

            jourSuppAnc = 8;
        }

        Double age= DifferenceDate.valAge(new Date(), Contratp.getPersonnel().getDateNaissance());
        if(Contratp.getPersonnel().getSexe().equals("Feminin") && age<=21 && Contratp.getPersonnel().getNombrEnfant()>0){
            jourSuppDam=2*Contratp.getPersonnel().getNombrEnfant();
        }
        if(Contratp.getPersonnel().getSexe().equals("Feminin") && age>21 && Contratp.getPersonnel().getNombrEnfant()>0){

            if(Contratp.getPersonnel().getNombrEnfant()>=4)jourSuppDam=2;
            if(Contratp.getPersonnel().getNombrEnfant()>=5)jourSuppDam=2*2;
            if(Contratp.getPersonnel().getNombrEnfant()>=6)jourSuppDam=2*3;
            if(Contratp.getPersonnel().getNombrEnfant()>=7)jourSuppDam=2*4;
            if(Contratp.getPersonnel().getNombrEnfant()>=8)jourSuppDam=2*5;
            if(Contratp.getPersonnel().getNombrEnfant()>=9)jourSuppDam=2*6;
        }

        if(Contratp.getPersonnel().getSituationMedaille()==1 ){
            jourSuppMed=1;
        }
        int rfp=(int) (jourSuppAnc+jourSuppDam+jourSuppMed);
        return (int) rfp+rf;
    }



    // 🔹 Méthode utilitaire pour éviter les nulls
    private BigDecimal safeBigDecimal(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }

    //@SuppressWarnings("null")
    public LivreDePaie calculbullFirst(ContratPersonnel ctratpersonnellz, PeriodePaie periodePaieActif, int anc){
        List<PrimePersonnel> listIndemniteBrut=new ArrayList<PrimePersonnel>();
        List<PrimePersonnel> listIndemniteNonBrut=new ArrayList<PrimePersonnel>();
        List<PrimePersonnel> listRetenueMutuelle=new ArrayList<PrimePersonnel>();
        List<PrimePersonnel> listRetenueSociale=new ArrayList<PrimePersonnel>();
        List<PrimePersonnel> listGainsNet=new ArrayList<PrimePersonnel>();
        List<PrimePersonnel> listIndemnite =  primePersonnelRepository.findByContratPersonnelPersonnelIdAndPeriodePaieId(ctratpersonnellz.getPersonnel().getId(), periodePaieActif.getId());
        if(listIndemnite.size()>0){
            for(PrimePersonnel kprme:listIndemnite){
                if(kprme.getPrime().getEtatImposition()==1)
                {
                    listIndemniteBrut.add(kprme);
                }
                if(kprme.getPrime().getEtatImposition()==2)
                {
                    listIndemniteNonBrut.add(kprme);
                }
                if(kprme.getPrime().getEtatImposition()==3)
                {
                    if(kprme.getPrime().getMtExedent()!=null)
                    {listIndemniteNonBrut.add(kprme);
                        listIndemniteNonBrut.add(kprme);}
                }
                if(kprme.getPrime().getEtatImposition()==4)
                {
                    listRetenueMutuelle.add(kprme);
                }
                if(kprme.getPrime().getEtatImposition()==5)
                {
                    listGainsNet.add(kprme);
                }
                if(kprme.getPrime().getEtatImposition()==6)
                {
                    listRetenueSociale.add(kprme);
                }
            }

        }

        LivreDePaie livrePaiecalpm = new LivreDePaie(ctratpersonnellz.getPersonnel().getMatricule(),ctratpersonnellz.getPersonnel().getNom()+" "+ctratpersonnellz.getPersonnel().getPrenom(), ctratpersonnellz.getPersonnel().getNombrePart(), anc, ctratpersonnellz.getCategorie().getSalaireDeBase(),BigDecimal.valueOf(5000), ctratpersonnellz.getIndemniteLogement(),BigDecimal.ZERO, BigDecimal.ZERO,ctratpersonnellz,null,periodePaieActif,listIndemniteBrut,listIndemniteNonBrut,listRetenueMutuelle,listGainsNet,listRetenueSociale);
        try {

            while (livrePaiecalpm.getNetPayer()!=ctratpersonnellz.getNetAPayer()) {
                BigDecimal nouvSursal=BigDecimal.ZERO;BigDecimal nouvDiff=BigDecimal.ZERO;BigDecimal nouvMontantBrutImp= BigDecimal.ZERO;
                nouvMontantBrutImp=ctratpersonnellz.getNetAPayer().multiply(livrePaiecalpm.getBrutImposable()).divide(livrePaiecalpm.getNetPayer());
                nouvDiff=nouvMontantBrutImp.subtract(livrePaiecalpm.getBrutImposable());
                nouvSursal=nouvDiff.add(livrePaiecalpm.getSursalaire());
                livrePaiecalpm = new LivreDePaie(ctratpersonnellz.getPersonnel().getMatricule(),ctratpersonnellz.getPersonnel().getNom()+" "+ctratpersonnellz.getPersonnel().getPrenom(), ctratpersonnellz.getPersonnel().getNombrePart(), anc, ctratpersonnellz.getCategorie().getSalaireDeBase(),nouvSursal, ctratpersonnellz.getIndemniteLogement(), BigDecimal.ZERO, BigDecimal.ZERO,ctratpersonnellz,null,periodePaieActif,listIndemniteBrut,listIndemniteNonBrut,listRetenueMutuelle,listGainsNet,listRetenueSociale);
                //	 logger.info("*********************SECOND BULLETIN********************############## SECOND BULLETIN #############-----------"+livrePaiecal.toString());
            }


        } catch (Exception e) {
            System.out.println("FINISH"+ e.getMessage());
        }
        return livrePaiecalpm;
    }

    public Float calculNbrepart(Integer nbEnfant, Personnel pers) {

        // Sécurité absolue
        if (pers == null) {
            return 0F;
        }

        return calculNbrepartValeurs(nbEnfant, pers.getSituationMatrimoniale());
    }

    /** Nombre de parts à partir de valeurs explicites (utilisé en simulation). */
    private Float calculNbrepartValeurs(Integer nbEnfant, Integer situation) {

        if (situation == null) {
            return 0F;
        }

        int enfants = (nbEnfant != null) ? nbEnfant : 0;

        float nbPart = 0F;

        // Célibataire (2), Divorcé (3), Veuf (4) sans enfant
        if ((situation == 2 || situation == 3 || situation == 4) && enfants == 0) {
            nbPart = 1F;
        }

        // Célibataire (2), Divorcé (3) avec enfants
        else if ((situation == 2 || situation == 3) && enfants > 0) {
            nbPart = 1.5F + (enfants * 0.5F);
        }

        // Marié (1) sans enfant
        else if (situation == 1 && enfants == 0) {
            nbPart = 2F;
        }

        // Marié (1) ou Veuf (4) avec enfants
        else if ((situation == 1 || situation == 4) && enfants > 0) {
            nbPart = 2F + (enfants * 0.5F);
        }

        // Plafond fiscal
        return Math.min(nbPart, 5F);
    }


//    public Float calculNbrepart44(Integer nbEnfant, Personnel pers) {
//
//        if (pers == null || pers.getSituationMatrimoniale()== null) {
//            return 0F;
//        }
//
//        if (nbEnfant == null) {
//            nbEnfant = 0;
//        }
//
//        Float nbPart = 0F;
//
//        Integer situation = pers.getSituationMatrimoniale();
//
//        if ((situation == 2 || situation == 3 || situation == 4) && nbEnfant == 0) {
//            nbPart = 1F;
//        }
//
//        else if ((situation == 2 || situation == 3) && nbEnfant > 0) {
//            nbPart = 1.5F + (nbEnfant * 0.5F);
//        }
//
//        else if (situation == 1 && nbEnfant == 0) {
//            nbPart = 2F;
//        }
//
//        else if ((situation == 1 || situation == 4) && nbEnfant > 0) {
//            nbPart = 2F + (nbEnfant * 0.5F);
//        }
//
//        if (nbPart > 5F) {
//            nbPart = 5F;
//        }
//
//        return nbPart;
//    }

    public Float calculNbrepartOld( Integer nbEnfant, Personnel pers){

        Float nbPart = 0F;


        if((pers.getSituationMatrimoniale() == 2 || pers.getSituationMatrimoniale() == 3 || pers.getSituationMatrimoniale() == 4) && nbEnfant == 0)
            nbPart = (float) 1;


        if((pers.getSituationMatrimoniale() == 2 || pers.getSituationMatrimoniale() == 3) && nbEnfant > 0){
            nbPart = (float) (1.5 + (nbEnfant * 0.5));

            if(nbPart>5)
                nbPart = (float) 5;
        }

        if(pers.getSituationMatrimoniale() == 1 && nbEnfant == 0)
            nbPart = (float) 2;


        if((pers.getSituationMatrimoniale() == 1 || pers.getSituationMatrimoniale() == 4) && nbEnfant > 0){
            nbPart = (float) (2 + (nbEnfant * 0.5));

            if(nbPart>5)
                nbPart = (float) 5;
        }
        return nbPart;
    }
    public  String dateToString(Date date, String sFormat){
        return new SimpleDateFormat(sFormat).format(date);
    }

    public  BigDecimal[] contratPersonnel(BigDecimal salaireCategoriel, Date dateEntree){

        BigDecimal[] tab = new BigDecimal[5];

        BigDecimal anciennete = BigDecimal.valueOf(0) ;


        Double age = DifferenceDate.valAge(new Date(), dateEntree);

        BigDecimal partieEntiere = BigDecimal.valueOf(age) ;
        BigDecimal partieApresVirg = (BigDecimal.valueOf(age).subtract(partieEntiere).divide(BigDecimal.valueOf(12) ));


        if(age>=2)
            anciennete = (BigDecimal) (salaireCategoriel.multiply(partieEntiere).divide(BigDecimal.valueOf(100)));

        tab[0] = anciennete;


        tab[1] = (BigDecimal) partieEntiere;
        tab[2] = (BigDecimal)(partieApresVirg);



        return tab;
    }

//	public BigDecimal calculCNPS(BigDecimal brutImposable,BigDecimal indemniteRepresentation){
//		BigDecimal cnps = (brutImposable + indemniteRepresentation);
//		if(cnps < 1647315.0)
//			cnps = (brutImposable + indemniteRepresentation) * 6.3 / 100;
//		else
//			cnps = 1647315 * 6.3 / 100;
//		return cnps;
//	}

    @Override
    public List<BulletinPaie> rechercherBulletinMois(PeriodePaie periodePaie) {
        // TODO Auto-generated method stub
        return bulletinPaieRepository.findByPeriodePaie(periodePaie);
    }

    @Override
    public BulletinPaieDTO generateLivreDePaie(Pageable pageable, Long idPeriode, List<LivreDePaie> livredepaieList) {
        BulletinPaieDTO bulletinDTO = new BulletinPaieDTO();
        List<BulletinPaie> bullList = new ArrayList<BulletinPaie>();

        PeriodePaie periodePaie = null;
        if (idPeriode != null) {
            Optional<PeriodePaie> periodeOpt = periodePaieRepository.findById(idPeriode);
            if (periodeOpt.isPresent()) {
                periodePaie = periodeOpt.get();
            }
        }

        if (periodePaie == null) {
            bulletinDTO.setRows(Collections.emptyList());
            bulletinDTO.setTotal(0L);
            bulletinDTO.setResult("echec");
            bulletinDTO.setMessage("Période introuvable");
            return bulletinDTO;
        }

        if (livredepaieList != null) {
            for (LivreDePaie livre : livredepaieList) {
                if (livre == null || livre.getBullpaie() == null || livre.getPeriodePaie() == null) {
                    continue;
                }
                if (!Objects.equals(livre.getPeriodePaie().getId(), idPeriode)) {
                    continue;
                }
                bullList.add(livre.getBullpaie());
            }
        }

        if (bullList.isEmpty()) {
            bulletinDTO.setRows(Collections.emptyList());
            bulletinDTO.setTotal(0L);
            bulletinDTO.setResult("echec");
            bulletinDTO.setMessage("Aucune donnée générée à confirmer");
            return bulletinDTO;
        }

        bulletinPaieRepository.deleteAll(bulletinPaieRepository.findByPeriodePaie(periodePaie));
        entityManager.flush();
        entityManager.clear();

        bulletinPaieRepository.saveAll(bullList);

        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), bullList.size());
        List<BulletinPaie> pageRows = start >= bullList.size() ? Collections.emptyList() : bullList.subList(start, end);

        bulletinDTO.setRows(pageRows);
        bulletinDTO.setTotal((long) bullList.size());
        bulletinDTO.setResult("success");
        return bulletinDTO;
    }

    @Override
    public List<BulletinPaie> rechercherBulletinMoisCalculer(
            PeriodePaie periodePaie, boolean etat) {
        // TODO Auto-generated method stub
        return bulletinPaieRepository.findByPeriodePaieAndCalculer(periodePaie,etat);
    }

//    @Override
//    public List<BulletinPaie> rechercherBulletinMoisCalculer(
//            PeriodePaie periodePaie, boolean etat) {
//        BulletinSpecialeDTO bulletinDTO = new BulletinSpecialeDTO();
//        List<BulletinSpeciale> bullList = new ArrayList<BulletinSpeciale>();
////		for(LivreDePaieV2 livre : livredepaieListV2)
//
//        for(LivreDePaieSpeciale livre : livreDePaieSpeciales){
//            BulletinSpeciale bull=  bulletinSpecialeRepository.findByBulletinAndPersonnelCalcultrue(livre.getContratPersonnel().getEmployee()             .getId(),livre.getPeriodePaie().getId());
//            if(bull==null){
//
//            }else{
//                if(!bull.getSpecialContract().getActif())
//                    bulletinSpecialeRepository.delete(bull);
//                else
//                    livre.getBulletinSpeciale().setId(bull.getId());
//            }
//
//            bullList.add(livre.getBulletinSpeciale());
//        }
//
//         bulletinSpecialeRepository.saveAll(bullList);
//      //  int start =(int) pageable.getOffset();Page<BulletinSpeciale> pageImpianto=null;
//     //   int end = (start + (int) pageable.getPageSize()) > bullList.size() ? bullList.size() : (start + pageable.getPageSize());
//       // pageImpianto=new PageImpl<BulletinSpeciale>(bullList.subList(start, end), pageable,bullList.size());
//
//        bulletinDTO.setRows(bullList);//pageImpianto.getContent());
//        bulletinDTO.setTotal(bullList.size());//pageImpianto.getTotalElements());
//
//
//        bulletinDTO.setResult("Bulletin generes avec succes");
//        return bulletinDTO.getRows();
//    }

    @Override
    public BulletinPaieDTO BulletinMoisCalculer(Pageable pageable,PeriodePaie periodePaie) {
        // TODO Auto-generated method stub
        BulletinPaieDTO bulletinPaieDTO = new BulletinPaieDTO();
        Page<BulletinPaie> page = bulletinPaieRepository.findByPeriodePaieAndCalculerTrue(pageable,periodePaie);
        bulletinPaieDTO.setRows(page.getContent());
        bulletinPaieDTO.setTotal(page.getTotalElements());
        if(page.getTotalElements()>0){bulletinPaieDTO.setResult("success");}else{bulletinPaieDTO.setResult("errors");}
        logger.info(new StringBuilder().append(">>>>> UTILISATEURS CHARGES AVEC SUCCES").toString());
        return bulletinPaieDTO;
    }

    @Override
    public BulletinSpecialeDTO BulletinMoisSpecialeCalculer(Pageable pageable, PeriodePaie periodePaie) {
        BulletinSpecialeDTO bulletinPaieDTO = new BulletinSpecialeDTO();
        Page<BulletinSpeciale> page = bulletinSpecialeRepository.findByPeriodePaieAndCalculerTrue(pageable,periodePaie);
        bulletinPaieDTO.setRows(page.getContent());
        bulletinPaieDTO.setTotal(page.getTotalElements());
        if(page.getTotalElements()>0){bulletinPaieDTO.setResult("success");}else{bulletinPaieDTO.setResult("errors");}
        logger.info(new StringBuilder().append(">>>>> UTILISATEURS CHARGES AVEC SUCCES").toString());
        return bulletinPaieDTO;
    }


    @Override
    public List<BulletinPaie> findBulletinByPeriodePaie(Long idPeriode) {
        // TODO Auto-generated method stub
        return bulletinPaieRepository.findByPeriodePaieId(idPeriode);
    }
    @Override
    public List<BulletinPaie> rechercherBulletinAnnuel(Long anneeId,Long Idpers) {
        // TODO Auto-generated method stub
        return bulletinPaieRepository.findByPeriodePaieAnneeIdAndContratPersonnelPersonnelIdAndCalculer(anneeId,Idpers,true);
    }

    @Override
    public List<BulletinPaie> rechercherBulletinAnnuelglobal(Long anneeId) {
        // TODO Auto-generated method stub
        return bulletinPaieRepository.findByPeriodePaieAnneeId(anneeId);
    }

    @Override
    public BigDecimal salaireMoyenMensuel(ContratPersonnel contratPersonnel) {
        // TODO Auto-generated method stub
        BigDecimal salairMoyenMensuelle = BigDecimal.ZERO;
        List<BulletinPaie> bulletinPaieList = bulletinPaieRepository.findTop12ByContratPersonnel(contratPersonnel);
        for(BulletinPaie bulletinPaie : bulletinPaieList){
            salairMoyenMensuelle = bulletinPaie.getTotalbrut().add(bulletinPaie.getIndemniteTransport()).add(salairMoyenMensuelle)   ;
        }

        salairMoyenMensuelle = salairMoyenMensuelle.divide(BigDecimal.valueOf(bulletinPaieList.size()));
        return salairMoyenMensuelle;
    }

    @Override
    public BigDecimal indemniteMoyenMensuel(ContratPersonnel contratPersonnel) {
        // TODO Auto-generated method stub
        BigDecimal indemniteRepresentationMoyenMensuelle = BigDecimal.ZERO;
        List<BulletinPaie> bulletinPaieList = bulletinPaieRepository.findTop12ByContratPersonnel(contratPersonnel);
        for(BulletinPaie bulletinPaie : bulletinPaieList){
            indemniteRepresentationMoyenMensuelle = bulletinPaie.getIndemniteRepresentation().add(bulletinPaie.getAutreNonImposable()).add(indemniteRepresentationMoyenMensuelle);
        }
        indemniteRepresentationMoyenMensuelle = indemniteRepresentationMoyenMensuelle.add(BigDecimal.valueOf(bulletinPaieList.size()) );
        return indemniteRepresentationMoyenMensuelle;
    }


    @Override
    public BigDecimal MensuelCn(PeriodePaie maperiode) {		// TODO Auto-generated method stub

        BigDecimal MensuelCn = BigDecimal.ZERO;
        List<BulletinPaie> bulletinPaieList = bulletinPaieRepository.findByPeriodePaie(maperiode);
        for(BulletinPaie bulletinPaie : bulletinPaieList){
            MensuelCn = bulletinPaie.getCn().add(MensuelCn) ;
        }

        return MensuelCn;

    }



    @Override
    public BigDecimal MensuelIgr(PeriodePaie maperiode) {
        // TODO Auto-generated method stub
        BigDecimal MensuelIgr = BigDecimal.ZERO;
        List<BulletinPaie> bulletinPaieList = bulletinPaieRepository.findByPeriodePaie(maperiode);
        for(BulletinPaie bulletinPaie : bulletinPaieList){
            MensuelIgr = bulletinPaie.getIgr().add(MensuelIgr) ;
        }

        return MensuelIgr;
    }


    @Override
    public BigDecimal MensuelIs(PeriodePaie maperiode) {
        // TODO Auto-generated method stub
        BigDecimal MensuelIs = BigDecimal.ZERO;
        List<BulletinPaie> bulletinPaieList = bulletinPaieRepository.findByPeriodePaie(maperiode);
        for(BulletinPaie bulletinPaie : bulletinPaieList){
            MensuelIs = bulletinPaie.getIts().add(MensuelIs) ;
        }

        return MensuelIs;
    }


    @Override
    public BigDecimal MensuelIgrPatron(PeriodePaie maperiode) {
        // TODO Auto-generated method stub
        BigDecimal MensuelIgrPatron = BigDecimal.ZERO;
        List<BulletinPaie> bulletinPaieList = bulletinPaieRepository.findByPeriodePaie(maperiode);
        for(BulletinPaie bulletinPaie : bulletinPaieList){
            MensuelIgrPatron = bulletinPaie.getImpotSalaire().add(MensuelIgrPatron) ;
        }

        return MensuelIgrPatron;
    }


    @Override
    public BigDecimal MensuelBrut(PeriodePaie maperiode) {
        // TODO Auto-generated method stub
        BigDecimal MensuelIgrPatron = BigDecimal.ZERO;
        List<BulletinPaie> bulletinPaieList = bulletinPaieRepository.findByPeriodePaie(maperiode);
        for(BulletinPaie bulletinPaie : bulletinPaieList){
            MensuelIgrPatron = bulletinPaie.getTotalbrut().add(MensuelIgrPatron) ;
        }

        return MensuelIgrPatron;
    }

    @Override
    public BigDecimal[] MensuelBaseCnpsSup(PeriodePaie maperiode) {
        return new BigDecimal[0];
    }


    @Override
    public BigDecimal MensuelCnAnne(Long anneeId) {
        // TODO Auto-generated method stub
        BigDecimal MensuelIgrPatron = BigDecimal.ZERO;
        List<BulletinPaie> bulletinPaieList = bulletinPaieRepository.findByPeriodePaieAnneeId(anneeId);
        for(BulletinPaie bulletinPaie : bulletinPaieList){
            MensuelIgrPatron = bulletinPaie.getCn().add(MensuelIgrPatron) ;
        }

        return MensuelIgrPatron;
    }


    @Override
    public BigDecimal MensuelIgrAnne(Long anneeId) {
        // TODO Auto-generated method stub
        BigDecimal MensuelIgrPatron = BigDecimal.ZERO;
        List<BulletinPaie> bulletinPaieList = bulletinPaieRepository.findByPeriodePaieAnneeId(anneeId);
        for(BulletinPaie bulletinPaie : bulletinPaieList){
            MensuelIgrPatron = bulletinPaie.getIgr().add(MensuelIgrPatron) ;
        }

        return MensuelIgrPatron;
    }


    @Override
    public BigDecimal MensuelBrutAnne(Long anneeId) {
        // TODO Auto-generated method stub
        BigDecimal MensuelIgrPatron = BigDecimal.ZERO;
        List<BulletinPaie> bulletinPaieList = bulletinPaieRepository.findByPeriodePaieAnneeId(anneeId);
        for(BulletinPaie bulletinPaie : bulletinPaieList){
            MensuelIgrPatron = bulletinPaie.getTotalbrut().add(MensuelIgrPatron) ;
        }

        return MensuelIgrPatron;
    }
//    @Override
//    public BigDecimal[] MensuelBaseCnpsSup(PeriodePaie maperiode) {
//        // TODO Auto-generated method stub
//        BigDecimal[] tab = new BigDecimal[2];
//        BigDecimal countff = BigDecimal.ZERO;BigDecimal Mensuelbasecnps = BigDecimal.ZERO;
//        List<BulletinPaie> bulletinPaieList = bulletinPaieRepository.findByPeriodePaie(maperiode);
//        for(BulletinPaie bulletinPaie : bulletinPaieList){
//            if(bulletinPaie.getBasecnps()>=1647315d ){
//                countff=countff+1;
//                Mensuelbasecnps = bulletinPaie.getBasecnps() + Mensuelbasecnps;
//            }
//        }
//        tab[0] = countff;
//        tab[1] = Mensuelbasecnps;
//        return tab;
//    }


    @Override
    public BigDecimal[] MensuelBaseCnpsSup70000(PeriodePaie maperiode) {
        // TODO Auto-generated method stub
        BigDecimal[] tab = new BigDecimal[2];
        BigDecimal countff = BigDecimal.ZERO;BigDecimal Mensuelbasecnps = BigDecimal.ZERO;
        List<BulletinPaie> bulletinPaieList = bulletinPaieRepository.findByPeriodePaie(maperiode);
        for(BulletinPaie bulletinPaie : bulletinPaieList){
            if(bulletinPaie.getBasecnps().compareTo(BigDecimal.valueOf(700000)) > 0 && bulletinPaie.getBasecnps().compareTo(BigDecimal.valueOf(3375000)) < 0 ){
                countff=countff.add(BigDecimal.valueOf(1));
                Mensuelbasecnps = bulletinPaie.getBasecnps().add(Mensuelbasecnps) ;
            }
        }
        tab[0] = countff;
        tab[1] = Mensuelbasecnps;
        return tab;
    }

    @Override
    public BigDecimal MensuelIsAnne(Long anneeId) {
        // TODO Auto-generated method stub
        BigDecimal MensuelIgrPatron = BigDecimal.ZERO;
        List<BulletinPaie> bulletinPaieList = bulletinPaieRepository.findByPeriodePaieAnneeId(anneeId);
        for(BulletinPaie bulletinPaie : bulletinPaieList){
            MensuelIgrPatron = bulletinPaie.getIts().add(MensuelIgrPatron);
        }

        return MensuelIgrPatron;
    }


    @Override
    public BigDecimal MensuelIgrPatronAnne(Long anneeId) {
        // TODO Auto-generated method stub
        BigDecimal MensuelIgrPatron = BigDecimal.ZERO;
        List<BulletinPaie> bulletinPaieList = bulletinPaieRepository.findByPeriodePaieAnneeId(anneeId);
        for(BulletinPaie bulletinPaie : bulletinPaieList){
            MensuelIgrPatron = bulletinPaie.getImpotSalaire().add(MensuelIgrPatron) ;
        }

        return MensuelIgrPatron;
    }

    @Override
    public BigDecimal[] MensuelBaseCnpsInf(PeriodePaie periodePaie) {

        BigDecimal[] tab = new BigDecimal[2];

        BigDecimal countff = BigDecimal.ZERO;
        BigDecimal mensuelBaseCnps = BigDecimal.ZERO;

        List<BulletinPaie> bulletinPaieList =
                bulletinPaieRepository.findByPeriodePaie(periodePaie);

        BigDecimal ZERO = BigDecimal.ZERO;
        BigDecimal PLAFOND = new BigDecimal("700000");

        for (BulletinPaie b : bulletinPaieList) {

            BigDecimal base = safe(b.getBasecnps());

            if (base.compareTo(ZERO) > 0 && base.compareTo(PLAFOND) < 0) {

                countff = countff.add(BigDecimal.ONE);
                mensuelBaseCnps = mensuelBaseCnps.add(base);
            }
        }

        tab[0] = countff;
        tab[1] = mensuelBaseCnps;

        return tab;
    }
    @Override
    public BigDecimal MensuelBrutImpAnne(Long anneeId) {
        // TODO Auto-generated method stub
        BigDecimal MensuelIgrPatron = BigDecimal.ZERO;
        List<BulletinPaie> bulletinPaieList = bulletinPaieRepository.findByPeriodePaieAnneeId(anneeId);
        for(BulletinPaie bulletinPaie : bulletinPaieList){
            MensuelIgrPatron = bulletinPaie.getBrutImposable().add(MensuelIgrPatron) ;
        }

        return MensuelIgrPatron;
    }



    @Override
    public BigDecimal MensuelJourtravail(PeriodePaie maperiode) {
        // TODO Auto-generated method stub
        BigDecimal MensuelIgrPatron = BigDecimal.ZERO;
        List<BulletinPaie> bulletinPaieList = bulletinPaieRepository.findByPeriodePaie(maperiode);
        for(BulletinPaie bulletinPaie : bulletinPaieList){
            MensuelIgrPatron = bulletinPaie.getJourTravail().add(MensuelIgrPatron) ;
        }

        return MensuelIgrPatron;
    }


    @Override
    public BigDecimal MensuelBrutImposable(PeriodePaie maperiode) {
        // TODO Auto-generated method stub
        BigDecimal MensuelIgrPatron = BigDecimal.ZERO;
        List<BulletinPaie> bulletinPaieList = bulletinPaieRepository.findByPeriodePaie(maperiode);
        for(BulletinPaie bulletinPaie : bulletinPaieList){
            MensuelIgrPatron = bulletinPaie.getBrutImposable().add(MensuelIgrPatron) ;
        }

        return MensuelIgrPatron;
    }


    @Override
    public List<BulletinPaie> rechercherBulletinAnneeCalculer(Long idanne,boolean etat) {
        // TODO Auto-generated method stub
        return bulletinPaieRepository.findByPeriodePaieAnneeIdAndCalculer(idanne, etat);
    }


    @Override
    public List<BulletinPaie> findAllBulletinByvirementforBanque(
            Long idPeriodePaie, Long idBanque) {
        // TODO Auto-generated method stub
        return bulletinPaieRepository.findByContratPersonnelPersonnelBanquekIdAndPeriodePaieIdAndCalculerTrue(idBanque,idPeriodePaie);
    }

    @Override
    public BigDecimal[] MasseSalarialdeLexo(PeriodePaie maperiode) {

        BigDecimal[] tab = new BigDecimal[2];

        BigDecimal countff = BigDecimal.ZERO;
        BigDecimal masseSalariale = BigDecimal.ZERO;

        List<BulletinPaie> list = bulletinPaieRepository
                .findByPeriodePaieAnneeIdAndCalculer(
                        maperiode.getAnnee().getId(), true
                );

        for (BulletinPaie b : list) {

            if (b == null || b.getContratPersonnel() == null
                    || b.getContratPersonnel().getTypeContrat() == null) {
                continue;
            }

            Long typeId = b.getContratPersonnel().getTypeContrat().getId();

            if (typeId == 1L || typeId == 2L) {

                countff = countff.add(BigDecimal.ONE);
                masseSalariale = masseSalariale.add(
                        safe(b.getTotalmassesalarial())
                );
            }
        }

        tab[0] = countff;
        tab[1] = masseSalariale;

        return tab;
    }

    @Override
    public BigDecimal MasseSalarialMois(PeriodePaie maperiode) {

        return bulletinPaieRepository
                .findByPeriodePaieIdAndCalculer(maperiode.getId() - 1L, true)
                .stream()
                .map(b -> safe(b.getTotalmassesalarial()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public Integer Nbrebulletin(Long idcontratPersonnel) {
        // TODO Auto-generated method stub
        return bulletinPaieRepository.findNbrebulletinTrueCount(idcontratPersonnel);
    }


    @Override
    public List<BulletinPaie> findBulletinByPeriodePaieContract(Long idPeriode) {
        // TODO Auto-generated method stub
        return bulletinPaieRepository.findByPeriodePaieIdAndContratPersonnelPersonnelCarecTrue(idPeriode);
    }




    public BulletinSpeciale toBulletinSpeciale(LivreDePaieSpeciale source) {

        if (source == null) {
            return null;
        }

        BulletinSpeciale target = new BulletinSpeciale();

        target.setMatricule(source.getMatricule());
        target.setNomPrenom(source.getNomPrenom());

        target.setAvceAcpte(source.getAvceAcpte());
        target.setPretAlios(source.getPretAlios());
        target.setRegularisation(source.getRegularisation());

        target.setJourTravail(source.getJourTravail());
        target.setTemptravail(source.getTemptravail());

        target.setNetPayer(source.getNetPayer());

        target.setSpecialContract(source.getContratPersonnel());
        target.setPeriodePaie(source.getPeriodePaie());

        // si tu veux aussi garder la relation
        // target.setBulletinSpeciale(source.getBulletinSpeciale());

        return target;
    }

    public List<PrintLs> calculerMasseSalarialeParTypeContrat(PeriodePaie periode) {
        List<Object[]> resultats = bulletinPaieRepository.getMasseSalarialeParTypeContrat(periode.getId());
        List<PrintLs> listPrint = new ArrayList<>();

        for (Object[] row : resultats) {
            String type = (String) row[0];
            BigDecimal total = (BigDecimal) row[1];

            PrintLs dto = new PrintLs();
            dto.setS1(type);
            dto.setTitle1(type + "s"); // ex : Contractuels
            dto.setValue1(total != null ? total : BigDecimal.ZERO);
            listPrint.add(dto);
        }
        return listPrint;
    }


    public List<PrintLs> calculerMasseSalarialeParSite(PeriodePaie periode) {
        List<Object[]> resultats = bulletinPaieRepository.getMasseSalarialeParSite(periode.getId());
        List<PrintLs> listPrint = new ArrayList<>();

        for (Object[] row : resultats) {
            String site = (String) row[0];
            BigDecimal total = (BigDecimal) row[1];

            PrintLs dto = new PrintLs();
            dto.setS1(site);
            dto.setTitle1(site ); // ex : Contractuels
            dto.setValue1(total != null ? total : BigDecimal.ZERO);
            listPrint.add(dto);
        }
        return listPrint;
    }


    public List<PrintLs> calculerEffectifParSiteAlaPaie(PeriodePaie periode) {
        List<Object[]> resultats = bulletinPaieRepository.getEffectifParSite(periode.getId());
        List<PrintLs> listPrint = new ArrayList<>();

        for (Object[] row : resultats) {
            String site = (String) row[0];
            Long total = ((Number) row[1]).longValue();


            PrintLs dto = new PrintLs();
            dto.setS1(site);
            dto.setTitle1(site ); // ex : Contractuels
            dto.setI1(total != null ? total.intValue() : 0);
            listPrint.add(dto);
        }
        return listPrint;
    }

    @Override
    public BulletinPaieDTO loadBulletinPaieSearch(Pageable pageable, String criteria) {
        BulletinPaieDTO bulletinPaieDTO = new BulletinPaieDTO();
        //Page<BulletinPaie> page = bulletinPaieRepository.findByPeriodePaieIdAndContratPersonnelPersonnelNomIgnoreCaseContaining(pageable, maperiode.getId(), search);
        Page<BulletinPaie> page = bulletinPaieRepository.findByContratPersonnelPersonnelNomContainingIgnoreCase( pageable, criteria);
        bulletinPaieDTO.setRows(page.getContent());
        bulletinPaieDTO.setTotal(page.getTotalElements());
        logger.info(new StringBuilder().append(">>>>> UTILISATEURS CHARGES AVEC SUCCES").toString());
        return bulletinPaieDTO;
    }

    @Override
    public BulletinPaieDTO finImprimbulletin(Long payrollId) {
        BulletinPaieDTO response = new BulletinPaieDTO();

        Optional<BulletinPaie> opt = bulletinPaieRepository.findById(payrollId);
        java.util.List<Societe> malist=societeService.findtsmois();

        if (!opt.isPresent()) {
            response.setRow(null);
            response.setTotal(0L);
            response.setResult(false);
            response.setStatus(false);
            response.setMessage("Aucun bulletin trouvé pour l'id " + payrollId);
            return response;
        }

        BulletinPaie bulletinPaie = opt.get();
        bulletinPaie.setListImprimBulletinPaie(getlistImpData(bulletinPaie));
        response.setRow(bulletinPaie);
        response.setTotal(1L);
        if(malist.size()>0)
        {
            response.setResult(malist.get(0).getUrlLogo());
        }else{
            response.setResult(true);
        }
        response.setStatus(true);
        return response;
    }



}
