import {
  Component,
  computed,
  DestroyRef,
  ElementRef,
  inject,
  OnDestroy,
  OnInit,
  signal,
  ViewChild
} from '@angular/core';

import { DatePipe } from '@angular/common';

import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators
} from '@angular/forms';

import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import {
  EMPTY,
  Observable,
  catchError,
  finalize,
  forkJoin,
  map,
  of,
  startWith,
  switchMap,
  tap,
  timer
} from 'rxjs';

import {
  FormationResponse
} from '../../../core/models/formation.model';

import {
  FormationModuleResponse
} from '../../../core/models/formation-module.model';

import {
  VideoRequest,
  VideoResponse
} from '../../../core/models/module-video.model';

import {
  FormationService
} from '../../../core/services/formation.service';

import {
  FormationModuleService
} from '../../../core/services/formation-module.service';

import {
  ModuleVideoService
} from '../../../core/services/module-video.service';

type VideoField = 'title' | 'videoUrl' | 'associatedText';
type ModalMode = 'form' | 'view' | 'delete' | null;

function notBlank(control: AbstractControl): ValidationErrors | null {
  return typeof control.value === 'string' &&
    control.value.trim().length > 0
    ? null
    : { notBlank: true };
}

function isHttpsUrl(value: string): boolean {
  try {
    const url = new URL(value);

    return (
      url.protocol === 'https:' &&
      url.hostname.length > 0 &&
      !url.username &&
      !url.password
    );
  } catch {
    return false;
  }
}

function httpsUrl(control: AbstractControl): ValidationErrors | null {
  const value = String(control.value ?? '').trim();

  if (!value) {
    return null;
  }

  return isHttpsUrl(value) ? null : { httpsUrl: true };
}

@Component({
  selector: 'app-module-videos',
  standalone: true,
  imports: [DatePipe, ReactiveFormsModule, RouterLink],
  templateUrl: './module-videos.html',
  styleUrl: './module-videos.scss'
})
export class ModuleVideos implements OnInit, OnDestroy {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly formationService = inject(FormationService);
  private readonly moduleService = inject(FormationModuleService);
  private readonly videoService = inject(ModuleVideoService);
  private readonly destroyRef = inject(DestroyRef);

  @ViewChild('videoDialog', { static: true })
  private videoDialog!: ElementRef<HTMLDialogElement>;

  @ViewChild('videoPlayer')
  private videoPlayer?: ElementRef<HTMLVideoElement>;

  readonly formation = signal<FormationResponse | null>(null);
  readonly currentModule = signal<FormationModuleResponse | null>(null);
  readonly videos = signal<VideoResponse[]>([]);

  readonly loading = signal(false);
  readonly working = signal(false);
  readonly busy = computed(() => this.loading() || this.working());

  readonly loadFailed = signal(false);
  readonly success = signal('');
  readonly error = signal('');

  readonly modalMode = signal<ModalMode>(null);
  readonly modalOpen = computed(() => this.modalMode() !== null);

  readonly editingId = signal<string | null>(null);
  readonly selectedVideo = signal<VideoResponse | null>(null);
  readonly pendingDeletion = signal<VideoResponse | null>(null);

  readonly playbackError = signal('');
  readonly serverErrors = signal<Record<string, string>>({});

  // Détection automatique de la durée.
  readonly detectedDuration = signal<number | null>(null);
  readonly detectingDuration = signal(false);
  readonly durationError = signal('');

  private detectedDurationUrl: string | null = null;

  readonly archived = computed(
    () => this.formation()?.status === 'ARCHIVED'
  );

  readonly playbackUrl = computed(() => {
    const value = this.selectedVideo()?.videoUrl.trim() ?? '';

    return isHttpsUrl(value) ? value : null;
  });

  readonly modulesLink = computed(() => [
    '/management/formations',
    this.formation()?.id ?? '',
    'modules'
  ]);

  readonly form = this.fb.nonNullable.group({
    title: [
      '',
      [
        Validators.required,
        notBlank,
        Validators.maxLength(200)
      ]
    ],
    videoUrl: [
      '',
      [
        Validators.required,
        httpsUrl,
        Validators.maxLength(2048)
      ]
    ],
    associatedText: ['', Validators.maxLength(50000)]
  });

  private formationId = '';
  private moduleId = '';

  ngOnInit(): void {
    this.initializeDurationDetection();

    this.route.paramMap
      .pipe(
        switchMap(params => {
          this.resetDialog();

          this.formationId = params.get('formationId') ?? '';
          this.moduleId = params.get('moduleId') ?? '';

          this.formation.set(null);
          this.currentModule.set(null);
          this.videos.set([]);

          return this.loadPage();
        }),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe();
  }

  ngOnDestroy(): void {
    this.stopPlayback();

    if (this.videoDialog.nativeElement.open) {
      this.videoDialog.nativeElement.close();
    }
  }

  refresh(): void {
    if (this.busy()) {
      return;
    }

    this.loadPage()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe();
  }

  openCreate(): void {
    if (!this.canModify()) {
      return;
    }

    this.clearMessages();
    this.editingId.set(null);

    this.form.reset({
      title: '',
      videoUrl: '',
      associatedText: ''
    });

    this.openDialog('form');
  }

  openEdit(video: VideoResponse): void {
    if (!this.canModify()) {
      return;
    }

    this.clearMessages();
    this.working.set(true);

    this.videoService
      .getById(this.formationId, this.moduleId, video.id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false))
      )
      .subscribe({
        next: result => {
          this.replaceVideo(result);
          this.editingId.set(result.id);

          // reset émet les changements et relance la détection.
          this.form.reset({
            title: result.title,
            videoUrl: result.videoUrl,
            associatedText: result.associatedText ?? ''
          });

          this.openDialog('form');
        },
        error: (error: HttpErrorResponse) => {
          this.error.set(this.errorMessage(error));
        }
      });
  }

  viewVideo(video: VideoResponse): void {
    if (this.busy()) {
      return;
    }

    this.clearMessages();
    this.working.set(true);

    this.videoService
      .getById(this.formationId, this.moduleId, video.id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false))
      )
      .subscribe({
        next: result => {
          this.replaceVideo(result);
          this.selectedVideo.set(result);
          this.playbackError.set('');

          this.openDialog('view');
        },
        error: (error: HttpErrorResponse) => {
          this.error.set(this.errorMessage(error));
        }
      });
  }

  saveVideo(): void {
    if (!this.canModify()) {
      return;
    }

    this.clearMessages();
    this.form.markAllAsTouched();

    if (this.form.invalid) {
      return;
    }

    if (!this.hasDetectedDuration()) {
      this.durationError.set(
        this.detectingDuration()
          ? 'Attendez la détection de la durée.'
          : 'La durée doit être détectée avant l’enregistrement.'
      );
      return;
    }

    const durationSeconds = this.detectedDuration();

    if (durationSeconds === null) {
      return;
    }

    const values = this.form.getRawValue();

    const request: VideoRequest = {
      title: values.title.trim(),
      videoUrl: values.videoUrl.trim(),
      associatedText: values.associatedText.trim() || null,
      durationSeconds
    };

    const videoId = this.editingId();

    const operation = videoId
      ? this.videoService.update(
          this.formationId,
          this.moduleId,
          videoId,
          request
        )
      : this.videoService.create(
          this.formationId,
          this.moduleId,
          request
        );

    this.working.set(true);

    operation
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false))
      )
      .subscribe({
        next: result => {
          this.replaceVideo(result);
          this.resetDialog();

          this.success.set(
            videoId
              ? 'Vidéo modifiée avec succès.'
              : 'Vidéo ajoutée avec succès.'
          );
        },
        error: (error: HttpErrorResponse) => {
          this.serverErrors.set(error.error?.fieldErrors ?? {});
          this.error.set(this.errorMessage(error));
        }
      });
  }

  hasDetectedDuration(): boolean {
    const currentUrl = this.form.controls.videoUrl.value.trim();

    return (
      !this.detectingDuration() &&
      this.detectedDuration() !== null &&
      this.detectedDurationUrl === currentUrl
    );
  }

  retryDurationDetection(): void {
    if (this.busy() || this.detectingDuration()) {
      return;
    }

    this.form.controls.videoUrl.updateValueAndValidity({
      emitEvent: true
    });
  }

  formatDuration(seconds: number): string {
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

  askDelete(video: VideoResponse): void {
    if (!this.canModify()) {
      return;
    }

    this.clearMessages();
    this.pendingDeletion.set(video);

    this.openDialog('delete');
  }

  confirmDelete(): void {
    if (!this.canModify()) {
      return;
    }

    const video = this.pendingDeletion();

    if (!video) {
      return;
    }

    this.clearMessages();
    this.working.set(true);

    this.videoService
      .delete(this.formationId, this.moduleId, video.id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false))
      )
      .subscribe({
        next: () => {
          this.videos.update(current =>
            current
              .filter(item => item.id !== video.id)
              .map((item, index) => ({
                ...item,
                position: index + 1
              }))
          );

          this.resetDialog();
          this.success.set('Vidéo supprimée avec succès.');
        },
        error: (error: HttpErrorResponse) => {
          this.error.set(this.errorMessage(error));
        }
      });
  }

  moveUp(video: VideoResponse): void {
    this.move(video, -1);
  }

  moveDown(video: VideoResponse): void {
    this.move(video, 1);
  }

  closeModal(): void {
    if (this.busy()) {
      return;
    }

    this.resetDialog();
    this.error.set('');
  }

  onDialogCancel(event: Event): void {
    event.preventDefault();
    this.closeModal();
  }

  onPlaybackError(): void {
    this.playbackError.set(
      "Impossible de lire cette vidéo. Vérifiez que l'URL pointe " +
      'vers un fichier vidéo accessible et compatible avec le navigateur.'
    );
  }

  fieldError(field: VideoField): string {
    const serverError = this.serverErrors()[field];

    if (serverError) {
      return serverError;
    }

    const control = this.form.controls[field];

    if (!control.touched) {
      return '';
    }

    if (
      control.hasError('required') ||
      control.hasError('notBlank')
    ) {
      return field === 'title'
        ? 'Le titre est obligatoire.'
        : "L'URL de la vidéo est obligatoire.";
    }

    if (control.hasError('httpsUrl')) {
      return 'Saisissez une URL HTTPS valide sans identifiants intégrés.';
    }

    if (control.hasError('maxlength')) {
      switch (field) {
        case 'title':
          return 'Le titre ne doit pas dépasser 200 caractères.';

        case 'videoUrl':
          return "L'URL ne doit pas dépasser 2048 caractères.";

        case 'associatedText':
          return 'Le texte ne doit pas dépasser 50000 caractères.';
      }
    }

    return '';
  }

  private initializeDurationDetection(): void {
    const control = this.form.controls.videoUrl;

    control.valueChanges
      .pipe(
        startWith(control.value),

        // Annule immédiatement la détection précédente.
        switchMap(value => {
          const url = value.trim();

          this.detectedDuration.set(null);
          this.detectedDurationUrl = null;
          this.detectingDuration.set(false);
          this.durationError.set('');

          if (!url || control.invalid) {
            return EMPTY;
          }

          this.detectingDuration.set(true);

          // Évite de charger un média à chaque frappe.
          return timer(400).pipe(
            switchMap(() => this.readVideoDuration(url)),

            tap(duration => {
              this.detectedDuration.set(duration);
              this.detectedDurationUrl = url;
              this.detectingDuration.set(false);
            }),

            catchError(() => {
              this.detectingDuration.set(false);

              this.durationError.set(
                'Impossible de détecter la durée. ' +
                'Vérifiez que l’URL pointe directement vers une vidéo ' +
                'accessible et compatible avec le navigateur.'
              );

              return EMPTY;
            })
          );
        }),

        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe();
  }

  private readVideoDuration(url: string): Observable<number> {
    return new Observable<number>(subscriber => {
      const video = document.createElement('video');

      video.preload = 'metadata';

      const timeoutId = window.setTimeout(() => {
        subscriber.error(
          new Error('Délai de détection dépassé.')
        );
      }, 20_000);

      const onMetadata = (): void => {
        const duration = video.duration;

        if (
          !Number.isFinite(duration) ||
          duration <= 0 ||
          duration > 604800
        ) {
          subscriber.error(
            new Error('Durée de vidéo invalide.')
          );
          return;
        }

        const roundedDuration =
          Math.round(duration * 1000) / 1000;

        if (roundedDuration <= 0) {
          subscriber.error(
            new Error('Durée de vidéo invalide.')
          );
          return;
        }

        subscriber.next(roundedDuration);
        subscriber.complete();
      };

      const onError = (): void => {
        subscriber.error(
          new Error('Chargement de la vidéo impossible.')
        );
      };

      video.addEventListener('loadedmetadata', onMetadata);
      video.addEventListener('error', onError);

      video.src = url;
      video.load();

      // Exécuté après réussite, erreur ou annulation.
      return () => {
        window.clearTimeout(timeoutId);

        video.removeEventListener('loadedmetadata', onMetadata);
        video.removeEventListener('error', onError);

        video.pause();
        video.removeAttribute('src');
        video.load();
      };
    });
  }

  private loadPage() {
    this.clearMessages();
    this.loading.set(true);
    this.loadFailed.set(false);

    if (!this.formationId || !this.moduleId) {
      this.loading.set(false);
      this.loadFailed.set(true);
      this.error.set('Identifiant de formation ou de module manquant.');

      return of(null);
    }

    return forkJoin({
      formation: this.formationService.getById(this.formationId),
      modules: this.moduleService.getModules(this.formationId),
      videos: this.videoService.getVideos(
        this.formationId,
        this.moduleId
      )
    }).pipe(
      map(result => {
        const module = result.modules.find(
          item => item.id === this.moduleId
        );

        if (!module) {
          throw new HttpErrorResponse({
            status: 404,
            statusText: 'Module introuvable'
          });
        }

        this.formation.set(result.formation);
        this.currentModule.set(module);
        this.videos.set(this.sortVideos(result.videos));

        return result;
      }),

      catchError((error: HttpErrorResponse) => {
        this.loadFailed.set(true);
        this.error.set(this.errorMessage(error));

        return of(null);
      }),

      finalize(() => this.loading.set(false))
    );
  }

  private move(video: VideoResponse, direction: -1 | 1): void {
    if (!this.canModify()) {
      return;
    }

    const current = this.videos();
    const index = current.findIndex(item => item.id === video.id);
    const targetIndex = index + direction;

    if (
      index < 0 ||
      targetIndex < 0 ||
      targetIndex >= current.length
    ) {
      return;
    }

    const reordered = [...current];

    [reordered[index], reordered[targetIndex]] = [
      reordered[targetIndex],
      reordered[index]
    ];

    this.clearMessages();
    this.working.set(true);

    this.videoService
      .reorder(
        this.formationId,
        this.moduleId,
        reordered.map(item => item.id)
      )
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.working.set(false))
      )
      .subscribe({
        next: result => {
          this.videos.set(this.sortVideos(result));
          this.success.set('Ordre des vidéos enregistré.');
        },
        error: (error: HttpErrorResponse) => {
          this.error.set(this.errorMessage(error));
        }
      });
  }

  private canModify(): boolean {
    return (
      !this.busy() &&
      !this.loadFailed() &&
      this.currentModule() !== null &&
      this.formation() !== null &&
      !this.archived()
    );
  }

  private replaceVideo(video: VideoResponse): void {
    this.videos.update(current =>
      this.sortVideos([
        ...current.filter(item => item.id !== video.id),
        video
      ])
    );
  }

  private sortVideos(videos: VideoResponse[]): VideoResponse[] {
    return [...videos].sort((a, b) => a.position - b.position);
  }

  private openDialog(mode: Exclude<ModalMode, null>): void {
    this.modalMode.set(mode);

    if (!this.videoDialog.nativeElement.open) {
      this.videoDialog.nativeElement.showModal();
    }
  }

  private stopPlayback(): void {
    const player = this.videoPlayer?.nativeElement;

    if (player) {
      player.pause();
      player.removeAttribute('src');
      player.load();
    }
  }

  private resetDialog(): void {
    this.stopPlayback();

    if (this.videoDialog.nativeElement.open) {
      this.videoDialog.nativeElement.close();
    }

    this.modalMode.set(null);
    this.editingId.set(null);
    this.selectedVideo.set(null);
    this.pendingDeletion.set(null);

    this.playbackError.set('');
    this.serverErrors.set({});

    // L'URL vide annule également une détection en cours.
    this.form.reset({
      title: '',
      videoUrl: '',
      associatedText: ''
    });
  }

  private clearMessages(): void {
    this.success.set('');
    this.error.set('');
    this.serverErrors.set({});
  }

  private errorMessage(error: HttpErrorResponse): string {
    switch (error.status) {
      case 0:
        return 'Impossible de contacter le serveur.';

      case 400:
        return 'Vérifiez les informations saisies.';

      case 401:
        return 'Votre session a expiré. Reconnectez-vous.';

      case 403:
        return (
          "Vous n'avez pas accès à cette formation. " +
          'Votre affectation a peut-être été retirée.'
        );

      case 404:
        return (
          'Formation, module ou vidéo introuvable. ' +
          'Actualisez la page.'
        );

      case 409:
        return (
          error.error?.message ??
          "L'opération est impossible. Actualisez puis réessayez."
        );

      default:
        return 'Une erreur est survenue. Réessayez.';
    }
  }
}