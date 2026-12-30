import {
  Component,
  ElementRef,
  OnDestroy,
  OnInit,
  ViewChild,
  computed,
  inject,
  signal
} from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, RouterLink } from '@angular/router';
import {
  EMPTY,
  Subject,
  Subscription,
  catchError,
  concatMap,
  defer,
  distinctUntilChanged,
  finalize,
  forkJoin,
  map,
  tap
} from 'rxjs';

import {
  FormationContentResponse,
  LearningNavigationItem,
  LearningVideoResponse
} from '../../../core/models/learning.model';

import {
  FormationProgressResponse
} from '../../../core/models/progress.model';

import {
  FORMATION_COVERS,
  VIDEO_THUMBNAILS
} from '../../../core/config/course-media';
import { ClientLearningService } from '../../../core/services/client-learning.service';
import { VideoPlaybackService } from '../../../core/services/video-playback.service';
import {
  ClientProgressService
} from '../../../core/services/client-progress.service';

interface PlaybackSession {
  formationId: string;
  moduleId: string;
  videoId: string;

  version: number | null;

  ready: boolean;
  blocked: boolean;
  closed: boolean;

  lastQueuedPosition: number | null;
  lastSavedPosition: number | null;
}

interface SaveJob {
  session: PlaybackSession;
  positionSeconds: number;
}

@Component({
  selector: 'app-learning',
  standalone: true,
  imports: [
    DatePipe,
    DecimalPipe,
    RouterLink
  ],
  templateUrl: './learning.html',
  styleUrl: './learning.scss'
})
export class Learning implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly learningService = inject(ClientLearningService);
  private readonly playbackService = inject(VideoPlaybackService);

  @ViewChild('videoPlayer')
  private videoPlayer?: ElementRef<HTMLVideoElement>;

  private routeSubscription?: Subscription;
  private contentSubscription?: Subscription;
  private videoSubscription?: Subscription;

  private readonly saveJobs = new Subject<SaveJob>();
  private saveSubscription?: Subscription;

  private expirationTimer: ReturnType<typeof setTimeout> | null = null;

  private currentSession: PlaybackSession | null = null;
  private pendingResumePosition = 0;

  private lastPeriodicSaveAt = 0;
  private pendingSaveCount = 0;

  private destroyed = false;
  private formationId = '';

  private readonly clientProgressService = inject(ClientProgressService);

  private formationProgressRequest?: Subscription;

  readonly progressRefreshToken = signal(0);
  readonly content = signal<FormationContentResponse | null>(null);
  readonly selectedVideo = signal<LearningVideoResponse | null>(null);

  readonly selectedVideoId = signal<string | null>(null);
  readonly selectedModuleTitle = signal('');

  readonly loadingContent = signal(false);
  readonly loadingVideo = signal(false);

  readonly error = signal('');
  readonly playbackError = signal('');
  readonly progressError = signal('');

  readonly accessBlocked = signal(false);
  readonly savingPosition = signal(false);
  readonly positionConflict = signal(false);

  readonly lastSavedAt = signal<string | null>(null);
  readonly resumeNotice = signal('');

  readonly busy = computed(
    () => this.loadingContent() || this.loadingVideo()
  );

  readonly navigation = computed<LearningNavigationItem[]>(() => {
    const formation = this.content();

    if (!formation) {
      return [];
    }

    return [...formation.modules]
      .sort((a, b) => a.position - b.position)
      .flatMap(module =>
        [...module.videos]
          .sort((a, b) => a.position - b.position)
          .map(video => ({
            moduleId: module.id,
            moduleTitle: module.title,
            video
          }))
      );
  });

  readonly currentIndex = computed(() =>
    this.navigation().findIndex(
      item => item.video.id === this.selectedVideoId()
    )
  );

  readonly hasPrevious = computed(() => this.currentIndex() > 0);

  readonly hasNext = computed(() => {
    const index = this.currentIndex();

    return index >= 0 && index < this.navigation().length - 1;
  });

  readonly playbackUrl = computed(() => {
    if (this.accessBlocked()) {
      return null;
    }

    const value = this.selectedVideo()?.videoUrl;

    if (!value) {
      return null;
    }

    try {
      const url = new URL(value);

      if (
        url.protocol !== 'https:' ||
        !url.hostname ||
        url.username ||
        url.password
      ) {
        return null;
      }

      return url.href;
    } catch {
      return null;
    }
  });

  readonly formationProgress =
  signal<FormationProgressResponse | null>(null);

readonly formationProgressPercentage = computed(
  () => this.formationProgress()?.progressPercentage ?? null
);

readonly completedVideoIds = computed(() => {
  const progress = this.formationProgress();

  if (!progress) {
    return new Set<string>();
  }

  return new Set(
    progress.modules.flatMap(module =>
      module.videos
        .filter(video => video.status === 'COMPLETED')
        .map(video => video.videoId)
    )
  );
});

onFormationProgressLoaded(
  progress: FormationProgressResponse
): void {
  if (progress.formationId === this.content()?.id) {
    this.formationProgress.set(progress);
  }
}

videoThumbnail(videoId: string): string | null {
  return VIDEO_THUMBNAILS[videoId] ?? null;
}

videoPoster(): string {
  const video = this.selectedVideo();

  if (!video) {
    return '';
  }

  return (
    VIDEO_THUMBNAILS[video.id] ??
    FORMATION_COVERS[video.formationId] ??
    ''
  );
}

  ngOnInit(): void {
    this.initializeSaveQueue();

    this.routeSubscription = this.route.paramMap
      .pipe(
        map(params => params.get('formationId') ?? ''),
        distinctUntilChanged()
      )
      .subscribe(formationId => {
        this.formationId = formationId;
        this.loadContent();
      });
  }

  ngOnDestroy(): void {
    // Capture la dernière position avant de retirer le lecteur.
    this.closeCurrentSession();

    this.destroyed = true;

    this.clearExpirationTimer();

    this.routeSubscription?.unsubscribe();
    this.contentSubscription?.unsubscribe();
    this.videoSubscription?.unsubscribe();

    this.formationProgressRequest?.unsubscribe();

    // Les sauvegardes déjà placées dans la file peuvent se terminer.
    this.saveJobs.complete();
  }

  refresh(): void {
    if (!this.busy()) {
      this.loadContent();
    }
  }

  selectVideo(item: LearningNavigationItem): void {
    if (
      this.busy() ||
      this.accessBlocked() ||
      !this.content()
    ) {
      return;
    }

    if (this.selectedVideoId() === item.video.id) {
      return;
    }

    this.loadVideo(item);
  }

  previousVideo(): void {
    if (!this.hasPrevious() || this.busy()) {
      return;
    }

    this.selectVideo(
      this.navigation()[this.currentIndex() - 1]
    );
  }

  nextVideo(): void {
    if (!this.hasNext() || this.busy()) {
      return;
    }

    this.selectVideo(
      this.navigation()[this.currentIndex() + 1]
    );
  }

  retryCurrentVideo(): void {
    if (this.busy() || this.accessBlocked()) {
      return;
    }

    const item = this.navigation().find(
      entry => entry.video.id === this.selectedVideoId()
    );

    if (item) {
      this.loadVideo(item);
    }
  }

  onLoadedMetadata(): void {
    const player = this.videoPlayer?.nativeElement;
    const session = this.currentSession;

    if (!player || !session || session.closed || session.blocked) {
      return;
    }

    const duration = player.duration;

    const target = Number.isFinite(duration)
      ? Math.min(
          this.pendingResumePosition,
          Math.max(0, duration)
        )
      : this.pendingResumePosition;

    try {
      if (target > 0) {
        player.currentTime = target;

        this.resumeNotice.set(
          `Reprise à ${this.formatTime(target)}.`
        );
      } else {
        this.resumeNotice.set('');
      }

      session.ready = true;
      this.lastPeriodicSaveAt = Date.now();
    } catch {
      session.ready = false;

      this.progressError.set(
        'Impossible de reprendre à la position enregistrée. Recharge la vidéo.'
      );
    }
  }

  onPlay(): void {
    this.lastPeriodicSaveAt = Date.now();
  }

  onTimeUpdate(): void {
    const player = this.videoPlayer?.nativeElement;
    const session = this.currentSession;

    if (
      !player ||
      !session?.ready ||
      session.blocked ||
      session.closed ||
      player.paused ||
      player.seeking
    ) {
      return;
    }

    if (Date.now() - this.lastPeriodicSaveAt < 10_000) {
      return;
    }

    this.lastPeriodicSaveAt = Date.now();
    this.queueCurrentPosition();
  }

  onPause(): void {
    const player = this.videoPlayer?.nativeElement;

    // Un déplacement peut déclencher une pause intermédiaire.
    if (player?.seeking) {
      return;
    }

    this.queueCurrentPosition();
  }

  onSeeked(): void {
    this.lastPeriodicSaveAt = Date.now();
    this.queueCurrentPosition();
  }

  onEnded(): void {
    // On conserve la position de fin.
    // Cela ne marque pas encore la formation comme terminée.
    this.queueCurrentPosition();
  }

  onPlaybackError(): void {
    if (!this.selectedVideo() || this.accessBlocked()) {
      return;
    }

    this.playbackError.set(
      'Impossible de lire cette vidéo. Vérifie son URL et le format du fichier.'
    );
  }

  savePositionNow(): void {
    this.queueCurrentPosition(true);
  }

  formatTime(seconds: number): string {
    const total = Math.max(0, Math.floor(seconds));

    const hours = Math.floor(total / 3600);
    const minutes = Math.floor((total % 3600) / 60);
    const remainingSeconds = total % 60;

    const mm = String(minutes).padStart(2, '0');
    const ss = String(remainingSeconds).padStart(2, '0');

    return hours > 0
      ? `${hours}:${mm}:${ss}`
      : `${mm}:${ss}`;
  }

  private loadContent(): void {
    this.contentSubscription?.unsubscribe();
    this.videoSubscription?.unsubscribe();
    this.formationProgressRequest?.unsubscribe();
    this.formationProgress.set(null);

    this.closeCurrentSession();
    this.clearExpirationTimer();

    this.content.set(null);
    this.selectedVideo.set(null);
    this.selectedVideoId.set(null);
    this.selectedModuleTitle.set('');

    this.error.set('');
    this.playbackError.set('');
    this.progressError.set('');
    this.resumeNotice.set('');
    this.lastSavedAt.set(null);
    this.positionConflict.set(false);
    this.accessBlocked.set(false);
    this.formationProgress.set(null);

    this.loadingVideo.set(false);

    if (!this.formationId) {
      this.error.set('Formation introuvable.');
      return;
    }

    this.loadingContent.set(true);

    this.contentSubscription = this.learningService
      .getContent(this.formationId)
      .pipe(
        finalize(() => this.loadingContent.set(false))
      )
      .subscribe({
        next: response => {
          this.content.set(response);
          this.loadFormationProgress(response.id);
          this.scheduleExpiration(response.accessExpiresAt);

          const firstVideo = this.navigation()[0];

          if (firstVideo && !this.accessBlocked()) {
            this.loadVideo(firstVideo);
          }
        },
        error: error => this.handleContentError(error)
      });
  }

  private loadVideo(item: LearningNavigationItem): void {
    this.videoSubscription?.unsubscribe();

    this.closeCurrentSession();

    this.selectedVideo.set(null);
    this.selectedVideoId.set(item.video.id);
    this.selectedModuleTitle.set(item.moduleTitle);

    this.error.set('');
    this.playbackError.set('');
    this.progressError.set('');
    this.resumeNotice.set('');
    this.lastSavedAt.set(null);
    this.positionConflict.set(false);

    this.loadingVideo.set(true);

    const formationId = this.formationId;

    this.videoSubscription = forkJoin({
      video: this.learningService.getVideo(
        formationId,
        item.moduleId,
        item.video.id
      ),
      position: this.playbackService.getPosition(
        formationId,
        item.moduleId,
        item.video.id
      )
    })
      .pipe(
        finalize(() => this.loadingVideo.set(false))
      )
      .subscribe({
        next: ({ video, position }) => {
          const resumePosition = position.positionSeconds;

          if (
            !Number.isFinite(resumePosition) ||
            resumePosition < 0 ||
            resumePosition > 604800
          ) {
            this.error.set(
              'La position renvoyée par le serveur est invalide.'
            );
            return;
          }

          this.currentSession = {
            formationId,
            moduleId: item.moduleId,
            videoId: item.video.id,
            version: position.version,
            ready: false,
            blocked: false,
            closed: false,
            lastQueuedPosition: null,
            lastSavedPosition: position.saved
              ? resumePosition
              : null
          };

          this.pendingResumePosition = resumePosition;
          this.lastSavedAt.set(position.updatedAt);

          this.selectedVideo.set(video);

          this.scheduleExpiration(video.accessExpiresAt);
        },
        error: error => this.handleContentError(error)
      });
  }

  private initializeSaveQueue(): void {
    this.saveSubscription = this.saveJobs
      .pipe(
        concatMap(job =>
          defer(() => {
            const session = job.session;

            if (session.blocked) {
              return EMPTY;
            }

            // La version est lue au moment de l'envoi.
            // Elle inclut donc le résultat de la sauvegarde précédente.
            return this.playbackService
              .savePosition(
                session.formationId,
                session.moduleId,
                session.videoId,
                {
                  positionSeconds: job.positionSeconds,
                  version: session.version
                }
              )
              .pipe(
                tap(response => {
                session.version = response.version;
                session.lastSavedPosition =
                  response.positionSeconds;

                if (!this.destroyed) {
                  // Une sauvegarde de l'ancienne vidéo peut se terminer
                  // après la sélection d'une autre vidéo de la même formation.
                  if (session.formationId === this.content()?.id) {
                    this.progressRefreshToken.update(value => value + 1);
                    this.loadFormationProgress(session.formationId);
                  }

                  if (this.isCurrentSession(session)) {
                    this.lastSavedAt.set(response.updatedAt);
                    this.progressError.set('');
                  }
                }
              }),
                catchError(error => {
                  this.handleSaveError(error, session);
                  return EMPTY;
                })
              );
          }).pipe(
            finalize(() => {
              this.pendingSaveCount--;

              if (!this.destroyed) {
                this.savingPosition.set(
                  this.pendingSaveCount > 0
                );
              }
            })
          )
        )
      )
      .subscribe();
  }

  private queueCurrentPosition(force = false): void {
    const session = this.currentSession;
    const player = this.videoPlayer?.nativeElement;

    if (
      !session ||
      !player ||
      !session.ready ||
      session.blocked ||
      session.closed ||
      this.accessBlocked()
    ) {
      return;
    }

    const position = player.currentTime;

    if (
      !Number.isFinite(position) ||
      position < 0 ||
      position > 604800
    ) {
      return;
    }

    const roundedPosition = Math.round(position * 1000) / 1000;

    if (
      !force &&
      session.lastQueuedPosition === roundedPosition
    ) {
      return;
    }

    session.lastQueuedPosition = roundedPosition;

    this.pendingSaveCount++;
    this.savingPosition.set(true);

    this.saveJobs.next({
      session,
      positionSeconds: roundedPosition
    });
  }

  private closeCurrentSession(): void {
    const session = this.currentSession;

    if (session && !session.closed) {
      this.queueCurrentPosition();

      // Les événements provoqués par le retrait du lecteur
      // ne doivent pas enregistrer une position égale à zéro.
      session.closed = true;
    }

    this.currentSession = null;

    const player = this.videoPlayer?.nativeElement;

    if (player) {
      player.pause();
      player.removeAttribute('src');
      player.load();
    }
  }

  private handleSaveError(
    error: unknown,
    session: PlaybackSession
  ): void {
    const status = error instanceof HttpErrorResponse
      ? error.status
      : 0;

    if (status === 409) {
      session.blocked = true;

      if (this.isCurrentSession(session)) {
        this.positionConflict.set(true);

        this.progressError.set(
          'La position a été modifiée dans un autre lecteur. ' +
          'Recharge cette vidéo pour récupérer la dernière position.'
        );
      }

      return;
    }

    if (status === 401 || status === 403 || status === 404) {
      session.blocked = true;

      if (this.isCurrentSession(session)) {
        this.blockAccess(
          status === 401
            ? 'Ta session a expiré. Reconnecte-toi.'
            : status === 403
              ? 'Ton accès à cette vidéo n’est plus autorisé.'
              : 'Cette vidéo n’est plus disponible.'
        );
      }

      return;
    }

    // Permet une nouvelle tentative sur la même position.
    session.lastQueuedPosition = null;

    if (this.isCurrentSession(session)) {
      this.progressError.set(
        status === 400
          ? 'La position de lecture a été refusée par le serveur.'
          : 'La position n’a pas pu être sauvegardée. ' +
            'Une nouvelle tentative sera faite pendant la lecture.'
      );
    }
  }

  private handleContentError(error: unknown): void {
    const status = error instanceof HttpErrorResponse
      ? error.status
      : 0;

    if (status === 401) {
      this.blockAccess(
        'Ta session a expiré. Reconnecte-toi.'
      );
      return;
    }

    if (status === 403) {
      this.blockAccess(
        'Tu n’as plus accès à cette formation. ' +
        'Consulte l’état de tes accès.'
      );
      return;
    }

    if (status === 404) {
      this.error.set(
        'La formation ou la vidéo est introuvable.'
      );
      return;
    }

    this.error.set(
      'Impossible de charger le contenu ou la position de lecture. Réessaie.'
    );
  }

  private blockAccess(message: string): void {
    if (this.currentSession) {
      this.currentSession.blocked = true;
      this.currentSession.ready = false;
    }

    this.clearExpirationTimer();

    this.accessBlocked.set(true);
    this.error.set(message);

    this.videoPlayer?.nativeElement.pause();
    this.selectedVideo.set(null);
  }

  private isCurrentSession(
    session: PlaybackSession
  ): boolean {
    return !this.destroyed && this.currentSession === session;
  }

  private scheduleExpiration(
    expiresAt: string | null
  ): void {
    this.clearExpirationTimer();

    if (!expiresAt) {
      return;
    }

    const timestamp = Date.parse(expiresAt);

    if (!Number.isFinite(timestamp)) {
      return;
    }

    const checkExpiration = (): void => {
      const remaining = timestamp - Date.now();

      if (remaining <= 0) {
        this.blockAccess(
          'Ton accès à cette formation a expiré.'
        );
        return;
      }

      this.expirationTimer = setTimeout(
        checkExpiration,
        Math.min(remaining, 2_147_483_647)
      );
    };

    checkExpiration();
  }

  private clearExpirationTimer(): void {
    if (this.expirationTimer !== null) {
      clearTimeout(this.expirationTimer);
      this.expirationTimer = null;
    }
  }

  private loadFormationProgress(formationId: string): void {
    this.formationProgressRequest?.unsubscribe();

    this.formationProgressRequest = this.clientProgressService
      .getFormationProgress(formationId)
      .subscribe({
        next: progress => {
          this.onFormationProgressLoaded(progress);
        },
        error: () => {
          // Conserve la dernière progression chargée.
          // Le lecteur vidéo continue de fonctionner.
        }
      });
  }
}