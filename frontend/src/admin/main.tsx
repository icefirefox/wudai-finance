import dayjs from 'dayjs';
import 'dayjs/locale/zh-cn';
import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter } from 'react-router';
import { App } from './App';
import './admin.css';

dayjs.locale('zh-cn');
createRoot(document.getElementById('root')!).render(<StrictMode><BrowserRouter basename="/admin"><App /></BrowserRouter></StrictMode>);
