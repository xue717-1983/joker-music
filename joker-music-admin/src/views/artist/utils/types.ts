interface FormItemProps {
  /** 用于判断是`新增`还是`修改` */
  title: string;
  artistId?: number;
  artistName: string;
  gender: number;
  birth: Date;
  area: string;
  introduction: string;
  avatarFile?: File | null;
}
interface FormProps {
  formInline: FormItemProps;
}

export type { FormItemProps, FormProps };
