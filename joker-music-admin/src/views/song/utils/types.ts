interface FormItemProps {
  /** 用于判断是`新增`还是`修改` */
  title: string;
  artistId: number;
  artistName: string;
  songId: number;
  songName: string;
  album: string;
  style: Array<string>;
  releaseTime: Date;
  coverFile?: File | null;
  audioFile?: File | null;
  audioDuration?: string;
  audioUrl?: string;
  audio?: string;
}
interface FormProps {
  formInline: FormItemProps;
}

export type { FormItemProps, FormProps };
