package com.nectux.mizan.hyban.paie.service;

import com.nectux.mizan.hyban.paie.dto.LivreDePaieDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Exécute la génération du livre de paie en arrière-plan afin d'éviter
 * les timeouts HTTP (le calcul peut durer ~20 minutes).
 *
 * {@code genererOptimiseMois1} est transactionnel et persiste les bulletins
 * en base : le job produit exactement le même résultat que l'appel synchrone.
 *
 * Les jobs sont conservés en mémoire : la génération est sérialisée via un
 * executor mono-thread pour éviter deux calculs lourds simultanés.
 */
@Service
public class GenerationJobService {

    private static final Logger logger = LoggerFactory.getLogger(GenerationJobService.class);

    public enum Status { RUNNING, SUCCESS, ERROR }

    public static class GenerationJob {
        private final String jobId;
        private volatile Status status = Status.RUNNING;
        private volatile LivreDePaieDTO result;
        private volatile String error;
        private final LocalDateTime createdAt = LocalDateTime.now();
        private volatile LocalDateTime finishedAt;

        GenerationJob(String jobId) {
            this.jobId = jobId;
        }

        public String getJobId() { return jobId; }
        public Status getStatus() { return status; }
        public LivreDePaieDTO getResult() { return result; }
        public String getError() { return error; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public LocalDateTime getFinishedAt() { return finishedAt; }
    }

    private final Map<String, GenerationJob> jobs = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "livre-paie-generation");
        t.setDaemon(true);
        return t;
    });

    @Autowired
    @Qualifier("bulletinPaieService")
    private BulletinPaieService bulletinPaieService;

    /**
     * Lance la génération de manière asynchrone et retourne le job créé.
     */
    public GenerationJob startGeneration(Long idPeriode) {
        purgeOldJobs();
        GenerationJob job = new GenerationJob(UUID.randomUUID().toString());
        jobs.put(job.getJobId(), job);
        executor.submit(() -> run(job, idPeriode));
        return job;
    }

    /** Supprime les jobs terminés depuis plus de 2 heures. */
    private void purgeOldJobs() {
        LocalDateTime limit = LocalDateTime.now().minusHours(2);
        jobs.values().removeIf(j ->
                j.getStatus() != Status.RUNNING && j.getFinishedAt() != null && j.getFinishedAt().isBefore(limit));
    }

    private void run(GenerationJob job, Long idPeriode) {
        try {
            logger.info(">>> [Job {}] Génération bulletins période id={} (async)", job.getJobId(), idPeriode);
            PageRequest page = PageRequest.of(0, Integer.MAX_VALUE, Direction.DESC, "id");
            LivreDePaieDTO dto = bulletinPaieService.genererOptimiseMois1(page, idPeriode);
            if (dto == null) {
                dto = new LivreDePaieDTO();
            }
            dto.setResult("success");
            job.result = dto;
            job.status = Status.SUCCESS;
            logger.info(">>> [Job {}] Génération terminée", job.getJobId());
        } catch (Throwable t) {
            logger.error(">>> [Job {}] Échec de la génération", job.getJobId(), t);
            job.error = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
            job.status = Status.ERROR;
        } finally {
            job.finishedAt = LocalDateTime.now();
        }
    }

    public GenerationJob findJob(String jobId) {
        return jobs.get(jobId);
    }
}
